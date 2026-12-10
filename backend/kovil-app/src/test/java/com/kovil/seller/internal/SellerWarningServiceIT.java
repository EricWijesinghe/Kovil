package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.seller.api.SellerDtos.WarningView;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Counts only sold-out warnings; reports the block only while it runs. */
class SellerWarningServiceIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-09T03:00:00Z");

  private static JdbcClient jdbc;
  private static SellerWarningService service;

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
    service = new SellerWarningService(new SellerWarningRepository(jdbc));
  }

  @Test
  void countsWarningsAndShowsActiveExposureBlockOnly() {
    long seller = seedUser();
    insertPenalty(seller, "SOLD_OUT_WARNING", NOW.minus(Duration.ofDays(30)), null);
    insertPenalty(seller, "SOLD_OUT_WARNING", NOW.minus(Duration.ofDays(2)), null);
    insertPenalty(
        seller, "EXPOSURE_BLOCK", NOW.minus(Duration.ofDays(20)), NOW.minus(Duration.ofDays(6)));
    Instant active = NOW.plus(Duration.ofDays(14));
    insertPenalty(seller, "EXPOSURE_BLOCK", NOW.minus(Duration.ofDays(1)), active);

    WarningView view = service.overview(seller, NOW);

    assertThat(view.count()).isEqualTo(2);
    assertThat(view.threshold()).isEqualTo(3);
    assertThat(view.blockDays()).isEqualTo(14);
    assertThat(view.exposureBlockedUntil()).isEqualTo(active);
    assertThat(view.history()).hasSize(4);
    assertThat(view.history().get(0).kind()).isEqualTo("EXPOSURE_BLOCK");
  }

  @Test
  void noBlockWhenNoActiveExposureBlock() {
    long seller = seedUser();

    WarningView view = service.overview(seller, NOW);

    assertThat(view.count()).isZero();
    assertThat(view.exposureBlockedUntil()).isNull();
    assertThat(view.history()).isEmpty();
  }

  private static void insertPenalty(
      long seller, String kind, Instant createdAt, Instant expiresAt) {
    jdbc.sql(
            """
            INSERT INTO seller_penalty (seller_user_id, kind, created_at, expires_at)
            VALUES (:s, :k, :c, :e)""")
        .param("s", seller)
        .param("k", kind)
        .param("c", java.sql.Timestamp.from(createdAt))
        .param("e", expiresAt == null ? null : java.sql.Timestamp.from(expiresAt))
        .update();
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
        .query(Long.class)
        .single();
  }
}
