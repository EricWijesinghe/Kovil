package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.auth.api.OtpChannel;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Runs the real SQL (atomic claim, single-winner markUsed) against PostgreSQL 17. Needs Docker. */
class JdbcAuthStoresTest extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static JdbcClient jdbc;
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
    userId =
        jdbc.sql("INSERT INTO users (public_id) VALUES (gen_random_uuid()) RETURNING id")
            .query(Long.class)
            .single();
  }

  @Test
  void otpAttemptBudgetIsEnforcedInSql() {
    JdbcOtpStore store = new JdbcOtpStore(jdbc);
    String bidx = "bidx-" + UUID.randomUUID();
    store.insert(
        OtpChannel.EMAIL, bidx, "hash", "203.0.113.7", NOW, NOW.plus(Duration.ofMinutes(5)));

    for (int i = 0; i < 5; i++) {
      assertThat(store.claimAttempt(bidx, NOW, 5)).isPresent();
    }
    assertThat(store.claimAttempt(bidx, NOW, 5)).isEmpty();
    assertThat(store.hasActive(bidx, NOW)).isTrue();
  }

  @Test
  void expiredOtpCannotBeClaimed() {
    JdbcOtpStore store = new JdbcOtpStore(jdbc);
    String bidx = "bidx-" + UUID.randomUUID();
    store.insert(OtpChannel.PHONE, bidx, "hash", "203.0.113.7", NOW, NOW.minusSeconds(1));

    assertThat(store.claimAttempt(bidx, NOW, 5)).isEmpty();
    assertThat(store.hasActive(bidx, NOW)).isFalse();
  }

  @Test
  void otpCanBeConsumedOnlyOnce() {
    JdbcOtpStore store = new JdbcOtpStore(jdbc);
    String bidx = "bidx-" + UUID.randomUUID();
    store.insert(
        OtpChannel.EMAIL, bidx, "hash", "203.0.113.7", NOW, NOW.plus(Duration.ofMinutes(5)));
    long id = store.claimAttempt(bidx, NOW, 5).orElseThrow().id();

    assertThat(store.consume(id)).isTrue();
    assertThat(store.consume(id)).isFalse();
  }

  @Test
  void refreshRotationHasOneWinner() {
    JdbcRefreshTokenStore store = new JdbcRefreshTokenStore(jdbc);
    String hash = "hash-" + UUID.randomUUID();
    store.insert(
        new RefreshTokenStore.NewToken(
            userId,
            UUID.randomUUID(),
            hash,
            Audience.CUSTOMER,
            NOW.plus(Duration.ofDays(30)),
            TestFixtures.INFO),
        NOW);
    long id = store.findByHash(hash).orElseThrow().id();

    assertThat(store.markUsed(id, NOW)).isTrue();
    assertThat(store.markUsed(id, NOW)).isFalse();
    assertThat(store.findByHash(hash).orElseThrow().used()).isTrue();
  }

  @Test
  void loginEventAcceptsUnknownUser() {
    Clock clock = Clock.fixed(NOW, java.time.ZoneOffset.UTC);
    LoginEvents events = new LoginEvents(jdbc, clock);

    events.record(
        null, LoginEvents.Method.PASSWORD, LoginEvents.Outcome.FAILURE, TestFixtures.INFO);
    events.record(
        userId, LoginEvents.Method.PASSWORD, LoginEvents.Outcome.SUCCESS, TestFixtures.INFO);
  }
}
