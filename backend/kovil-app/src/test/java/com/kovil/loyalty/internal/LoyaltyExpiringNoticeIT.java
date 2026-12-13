package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/** Points lapsing within the 30-day notice window (C-68), against real lots. */
class LoyaltyExpiringNoticeIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static final AtomicLong PHONE = new AtomicLong(System.nanoTime() % 100_000_000L);

  private static JdbcClient jdbc;
  private static TransactionTemplate tx;
  private static LoyaltyQueryRepository queries;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DriverManagerDataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
    queries = new LoyaltyQueryRepository(jdbc);
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + String.format("%08d", PHONE.incrementAndGet()))
        .query(Long.class)
        .single();
  }

  /** Earns at a time whose policy-length lot lapses {@code daysAfterNow} days after NOW. */
  private static void earnExpiringIn(long user, long daysAfterNow, long points, String key) {
    Instant earnedAt =
        NOW.plusSeconds(daysAfterNow * 86_400L)
            .atZone(ZoneOffset.UTC)
            .minusMonths(new PointsPolicyStore(jdbc).current().expiryMonths())
            .toInstant();
    LoyaltyLedgerRepository repo = new LoyaltyLedgerRepository(jdbc);
    tx.executeWithoutResult(
        s ->
            new LoyaltyLedger(
                    repo, Clock.fixed(earnedAt, ZoneOffset.UTC), new PointsPolicyStore(jdbc))
                .earn(user, "EARN_CHECKIN", key, points));
  }

  @Test
  void countsOnlyLotsLapsingInsideTheWindow() {
    long user = newUser();
    earnExpiringIn(user, 20, 300L, "soon");
    earnExpiringIn(user, 60, 500L, "later");

    var expiring = queries.expiringBetween(user, NOW, NOW.plusSeconds(30 * 86_400L));

    assertThat(expiring.points()).isEqualTo(300L);
    assertThat(expiring.firstAt()).isAfter(NOW).isBefore(NOW.plusSeconds(21 * 86_400L));
  }

  @Test
  void lotsAlreadyLapsedAreNotCounted() {
    long user = newUser();
    earnExpiringIn(user, -1, 200L, "gone");

    var expiring = queries.expiringBetween(user, NOW, NOW.plusSeconds(30 * 86_400L));

    assertThat(expiring.points()).isZero();
    assertThat(expiring.firstAt()).isNull();
  }
}
