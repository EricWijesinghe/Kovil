package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Launch take rate is 3 % on the migrated database; the 4 % v1 row is kept as history. */
class LaunchCommissionIT extends PostgresIntegrationTest {

  private static FeePolicyRepository policies;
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
    policies = new FeePolicyRepository(jdbc);
  }

  @Test
  void orderOf58000HasCommission1740AndPaymentFee870AndSettles55390() {
    FeePolicy policy = policies.current(null, Instant.now());

    FeeSplit split = FeeCalculator.split(58_000L, policy);

    assertThat(policy.rateBp()).isEqualTo(300);
    assertThat(split.commissionKrw()).isEqualTo(1_740L);
    assertThat(split.pgFeeKrw()).isEqualTo(870L);
    assertThat(split.payableKrw()).isEqualTo(55_390L);
  }

  @Test
  void fourPercentLaunchRowRemainsAsHistory() {
    Integer v1Rate =
        jdbc.sql("SELECT rate_bp FROM fee_policy WHERE category_id IS NULL AND version = 1")
            .query(Integer.class)
            .single();

    assertThat(v1Rate).isEqualTo(400);
  }
}
