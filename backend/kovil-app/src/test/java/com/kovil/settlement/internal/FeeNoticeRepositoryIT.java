package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Upcoming and recently published rate changes show; old published ones do not.
 */
class FeeNoticeRepositoryIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static SettlementStatementRepository repository;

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
    repository = new SettlementStatementRepository(jdbc);
  }

  @Test
  void upcomingPaymentFeeIncreaseIsListedWithPreviousRateAndOldPublishedChangeIsNot() {
    Instant now = Instant.now();
    UUID upcoming = UUID.randomUUID();
    UUID stale = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO payment_method_fee_policy (id, version, method, rate_bp, effective_from, published_at)
            VALUES (:up, 90, 'BANK_TRANSFER', 260, :future, :now),
                   (:st, 91, 'BANK_TRANSFER', 270, :past, :oldPublish)""")
        .param("up", upcoming)
        .param("st", stale)
        .param("future", ts(now.plus(Duration.ofDays(40))))
        .param("past", ts(now.minus(Duration.ofDays(100))))
        .param("now", ts(now))
        .param("oldPublish", ts(now.minus(Duration.ofDays(200))))
        .update();

    List<FeeNoticeView> notices = repository.feeNotices(now);

    assertThat(notices)
        .filteredOn(n -> "PAYMENT".equals(n.kind()) && "BANK_TRANSFER".equals(n.method()))
        .extracting(FeeNoticeView::rateBp)
        .contains(260)
        .doesNotContain(270);
    assertThat(notices)
        .filteredOn(n -> n.rateBp() == 260)
        .allSatisfy(n -> assertThat(n.previousRateBp()).isNotNull());
  }

  private static java.sql.Timestamp ts(Instant instant) {
    return java.sql.Timestamp.from(instant);
  }
}
