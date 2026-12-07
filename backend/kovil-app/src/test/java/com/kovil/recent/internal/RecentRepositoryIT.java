package com.kovil.recent.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.recent.api.RecentDtos.RecentCard;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Real SQL for recently viewed: dedupe, live-only, newest-first cap, clear. Needs Docker. */
class RecentRepositoryIT extends PostgresIntegrationTest {

  private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

  private static JdbcClient jdbc;
  private static RecentRepository repo;
  private static final AtomicLong PHONE_SEQ = new AtomicLong();
  private static long sellerId;
  private static long categoryId;

  @BeforeAll
  static void migrateAndSeed() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    repo = new RecentRepository(jdbc);
    sellerId = newUser();
    categoryId =
        jdbc.sql("INSERT INTO categories (slug) VALUES ('recent-it') RETURNING id")
            .query(Long.class)
            .single();
  }

  @Test
  void upsertDedupesAndKeepsNewestTime() {
    long user = newUser();
    UUID product = newProduct("LIVE", 1000);

    assertThat(repo.upsertView(user, product, T0.plusSeconds(60))).isEqualTo(1);
    assertThat(repo.upsertView(user, product, T0)).isEqualTo(1);

    assertThat(countFor(user)).isEqualTo(1);
    assertThat(viewedAt(user, product)).isEqualTo(T0.plusSeconds(60));
  }

  @Test
  void nonLiveProductIsNotRecorded() {
    long user = newUser();
    UUID draft = newProduct("DRAFT", 1000);

    assertThat(repo.upsertView(user, draft, T0)).isZero();
    assertThat(countFor(user)).isZero();
  }

  @Test
  void trimKeepsOnlyNewestRows() {
    long user = newUser();
    for (int i = 0; i < 105; i++) {
      repo.upsertView(user, newProduct("LIVE", 1000), T0.plusSeconds(i));
    }

    repo.trimTo(user, 100);

    assertThat(countFor(user)).isEqualTo(100);
    List<RecentCard> cards = repo.listForUser(user, "en", 100);
    assertThat(cards).hasSize(100);
    assertThat(cards.get(0).priceKrw()).isEqualTo(1000);
  }

  @Test
  void listSkipsProductsThatWentOffShelf() {
    long user = newUser();
    UUID live = newProduct("LIVE", 2000);
    UUID paused = newProduct("LIVE", 3000);
    repo.upsertView(user, live, T0);
    repo.upsertView(user, paused, T0.plusSeconds(1));
    jdbc.sql("UPDATE products SET status = 'PAUSED' WHERE public_id = :pid")
        .param("pid", paused)
        .update();

    List<RecentCard> cards = repo.listForUser(user, "en", 100);
    assertThat(cards).extracting(RecentCard::id).containsExactly(live);
  }

  @Test
  void clearRemovesEverythingForOneUserOnly() {
    long user = newUser();
    long other = newUser();
    UUID product = newProduct("LIVE", 1000);
    repo.upsertView(user, product, T0);
    repo.upsertView(other, product, T0);

    assertThat(repo.deleteAll(user)).isEqualTo(1);
    assertThat(countFor(user)).isZero();
    assertThat(countFor(other)).isEqualTo(1);
  }

  private static long newUser() {
    return jdbc.sql(
            "INSERT INTO users (public_id, phone) VALUES (gen_random_uuid(), :phone) RETURNING id")
        .param("phone", String.format("+8210%08d", PHONE_SEQ.incrementAndGet()))
        .query(Long.class)
        .single();
  }

  private static UUID newProduct(String status, long price) {
    UUID publicId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO products (public_id, seller_id, category_id, status, title, price_krw)
            VALUES (:pid, :seller, :cat, :status, 'Test', :price)
            """)
        .param("pid", publicId)
        .param("seller", sellerId)
        .param("cat", categoryId)
        .param("status", status)
        .param("price", price)
        .update();
    return publicId;
  }

  private static long countFor(long user) {
    return jdbc.sql("SELECT count(*) FROM recently_viewed WHERE user_id = :uid")
        .param("uid", user)
        .query(Long.class)
        .single();
  }

  private static Instant viewedAt(long user, UUID product) {
    return jdbc.sql(
            """
            SELECT rv.viewed_at FROM recently_viewed rv JOIN products p ON p.id = rv.product_id
            WHERE rv.user_id = :uid AND p.public_id = :pid
            """)
        .param("uid", user)
        .param("pid", product)
        .query((rs, n) -> rs.getTimestamp(1).toInstant())
        .single();
  }
}
