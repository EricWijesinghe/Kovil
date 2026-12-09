package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.recs.api.RecsDtos.FeedPage;
import com.kovil.system.SettingsService;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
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
    SettingsService settings = Mockito.mock(SettingsService.class);
    Mockito.when(settings.resolveLong(FeedService.EXPLORE_EVERY_KEY)).thenReturn(5L);
    service = new FeedService(new FeedRepository(jdbc), Clock.systemUTC(), settings);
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
