package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.recs.api.RecsDtos.FeedPage;
import com.kovil.recs.internal.FeedRanker.Candidate;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Feed response shape and offset paging over real V1..V37 tables, guest path.
 */
class FeedFlowIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static FeedService service;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    service =
        new FeedService(
            new FeedRepository(jdbc), new RecoWeightsRepository(jdbc), Clock.systemUTC());
  }

  @Test
  void guestFeedHasRankedShapeAndPagesByCursor() {
    long seller = user();
    long category =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
            .param("s", "cat-" + UUID.randomUUID())
            .query(Long.class)
            .single();
    product(seller, category, "A");
    product(seller, category, "B");

    FeedPage page = service.home(null, null, 1, "en");
    FeedPage next = service.home(null, page.nextCursor(), 1, "en");

    assertThat(page.items()).hasSize(1);
    assertThat(page.items().get(0).source()).isEqualTo("RANKED");
    assertThat(page.items().get(0).priceKrw()).isPositive();
    assertThat(page.nextCursor()).isEqualTo("1");
    assertThat(next.items()).hasSize(1);
    assertThat(next.items().get(0).id()).isNotEqualTo(page.items().get(0).id());
  }

  @Test
  void tunedExploreRatioMovesTheExplorationTileInTheRealFeed() {
    long seller = user();
    long category =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
            .param("s", "cat-" + UUID.randomUUID())
            .query(Long.class)
            .single();
    product(seller, category, "A");
    product(seller, category, "B");
    jdbc.sql("UPDATE reco_weights SET explore_every = 2 WHERE id = 1").update();
    try {
      FeedPage page = service.home(null, null, 2, "en");

      assertThat(page.items()).hasSize(2);
      assertThat(page.items().get(0).source()).isEqualTo("RANKED");
      assertThat(page.items().get(1).source()).isEqualTo("EXPLORATION");
    } finally {
      jdbc.sql("UPDATE reco_weights SET explore_every = 5 WHERE id = 1").update();
    }
  }

  @Test
  void exposureBlockHidesOnlyProductsCreatedSinceTheBlock() {
    long seller = user();
    long category =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
            .param("s", "cat-" + UUID.randomUUID())
            .query(Long.class)
            .single();
    UUID before = product(seller, category, "Before block");
    jdbc.sql("UPDATE products SET created_at = now() - interval '2 days' WHERE public_id = :p")
        .param("p", before)
        .update();
    jdbc.sql(
            "INSERT INTO seller_penalty (seller_user_id, kind, created_at, expires_at)"
                + " VALUES (:s, 'EXPOSURE_BLOCK', now() - interval '1 hour', now() + interval '14 days')")
        .param("s", seller)
        .update();
    UUID during = product(seller, category, "During block");
    Instant now = Instant.now();

    List<UUID> ids =
        new FeedRepository(jdbc)
            .candidates(now.minus(Duration.ofDays(30)), Map.of(), now).stream()
                .map(Candidate::publicId)
                .toList();

    assertThat(ids).contains(before).doesNotContain(during);

    jdbc.sql(
            "UPDATE seller_penalty SET expires_at = now() - interval '1 minute' WHERE seller_user_id = :s")
        .param("s", seller)
        .update();
    List<UUID> afterExpiry =
        new FeedRepository(jdbc)
            .candidates(now.minus(Duration.ofDays(30)), Map.of(), now).stream()
                .map(Candidate::publicId)
                .toList();
    assertThat(afterExpiry).contains(before, during);
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone, role) VALUES (:p, 'SELLER') RETURNING id")
        .param(
            "p", "+8210" + Math.floorMod(UUID.randomUUID().getMostSignificantBits(), 100_000_000L))
        .query(Long.class)
        .single();
  }

  private static UUID product(long seller, long category, String title) {
    return jdbc.sql(
            """
            INSERT INTO products (seller_id, category_id, status, title, price_krw)
            VALUES (:s, :c, 'LIVE', :t, 20000) RETURNING public_id
            """)
        .param("s", seller)
        .param("c", category)
        .param("t", title)
        .query(UUID.class)
        .single();
  }
}
