package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Cumulative refund columns and the payable bound live in SQL. */
class SettlementPartialRefundIT extends PostgresIntegrationTest {

  private static final UUID FEE_POLICY_ID = UUID.fromString("0196a000-0000-7000-8000-000000000001");

  private static SettlementRepository repository;
  private static JdbcClient jdbc;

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
    repository = new SettlementRepository(jdbc);
  }

  @Test
  void partialRefundIsCumulativeAndReducesPendingPayable() {
    long sellerId = seedUser();
    UUID line = UUID.randomUUID();
    repository.insertPending(
        line,
        UUID.randomUUID(),
        sellerId,
        new FeePolicy(FEE_POLICY_ID, 400, 150),
        new FeeSplit(1000L, 60L, 40L, 900L));

    repository.applyRefund(line, 360L, 40L, "PENDING");
    repository.applyRefund(line, 90L, 10L, "PENDING");

    SettlementRepository.SettlementRow row = repository.lockRow(line).orElseThrow();
    assertThat(row.refundedKrw()).isEqualTo(500L);
    assertThat(row.remainingGrossKrw()).isEqualTo(500L);
    assertThat(row.remainingPayableKrw()).isEqualTo(450L);
    assertThat(repository.pendingPayableKrw(sellerId)).isEqualTo(450L);
  }

  @Test
  void databaseRefusesRefundPastPayable() {
    long sellerId = seedUser();
    UUID line = UUID.randomUUID();
    repository.insertPending(
        line,
        UUID.randomUUID(),
        sellerId,
        new FeePolicy(FEE_POLICY_ID, 400, 150),
        new FeeSplit(1000L, 60L, 40L, 900L));

    assertThatThrownBy(() -> repository.applyRefund(line, 901L, 0L, "PENDING"))
        .isInstanceOf(DataAccessException.class);
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
        .query(Long.class)
        .single();
  }
}
