package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.security.SecureRandom;
import java.time.Instant;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Real SQL for single-use step-up grants and the consumed-table purge. Needs Docker. */
class StepUpGrantRepositoryIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final Instant LATER = NOW.plusSeconds(300);

  private static JdbcClient jdbc;
  private static StepUpGrantRepository grants;
  private static long userId;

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
    grants = new StepUpGrantRepository(jdbc);
    userId =
        jdbc.sql("INSERT INTO users (public_id) VALUES (gen_random_uuid()) RETURNING id")
            .query(Long.class)
            .single();
  }

  @Test
  void grantIsConsumedExactlyOnce() {
    byte[] hash = randomHash();
    grants.insert(hash, userId, LATER);

    assertThat(grants.consume(hash, userId, NOW)).isTrue();
    assertThat(grants.consume(hash, userId, NOW)).isFalse();
  }

  @Test
  void expiredOrForeignGrantIsNotConsumed() {
    byte[] expired = randomHash();
    grants.insert(expired, userId, NOW.minusSeconds(1));
    byte[] hash = randomHash();
    grants.insert(hash, userId, LATER);

    assertThat(grants.consume(expired, userId, NOW)).isFalse();
    assertThat(grants.consume(hash, userId + 1_000_000L, NOW)).isFalse();
    assertThat(grants.consume(hash, userId, NOW)).isTrue();
  }

  @Test
  void purgeRemovesOnlyExpiredConsumedRows() {
    byte[] old = randomHash();
    grants.insert(old, userId, NOW.minusSeconds(60));
    grants.consume(old, userId, NOW.minusSeconds(120));
    byte[] live = randomHash();
    grants.insert(live, userId, LATER);
    grants.consume(live, userId, NOW);

    grants.purgeConsumed(NOW);

    assertThat(consumedCount(old)).isZero();
    assertThat(consumedCount(live)).isEqualTo(1);
  }

  private static long consumedCount(byte[] hash) {
    return jdbc.sql("SELECT count(*) FROM step_up_consumed WHERE token_hash = :h")
        .param("h", hash)
        .query(Long.class)
        .single();
  }

  private static byte[] randomHash() {
    byte[] raw = new byte[32];
    new SecureRandom().nextBytes(raw);
    return raw;
  }
}
