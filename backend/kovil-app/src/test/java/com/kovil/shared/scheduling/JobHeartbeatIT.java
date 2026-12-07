package com.kovil.shared.scheduling;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class JobHeartbeatIT extends PostgresIntegrationTest {

  private static JobHeartbeat heartbeats;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    JdbcClient jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    heartbeats = new JobHeartbeat(jdbc);
  }

  @Test
  void unknownJobHasNoLastRun() {
    assertThat(heartbeats.lastRun("never-ran-job")).isEmpty();
  }

  @Test
  void beatStoresAndOverwritesTheLastRun() {
    Instant first = Instant.parse("2026-12-08T01:00:00Z");
    Instant second = Instant.parse("2026-12-08T02:00:00Z");

    heartbeats.beat("heartbeat-it-job", first);
    heartbeats.beat("heartbeat-it-job", second);

    assertThat(heartbeats.lastRun("heartbeat-it-job")).contains(second);
  }
}
