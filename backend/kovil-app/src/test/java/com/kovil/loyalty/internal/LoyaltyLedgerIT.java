package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/** FIFO spend, rollback on short balance, expiry and the double-entry zero-sum trigger (V33). */
class LoyaltyLedgerIT extends PostgresIntegrationTest {

  private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
  private static final AtomicLong PHONE = new AtomicLong(System.nanoTime() % 100_000_000L);

  private static JdbcClient jdbc;
  private static TransactionTemplate tx;
  private static LoyaltyLedgerRepository repo;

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
    repo = new LoyaltyLedgerRepository(jdbc);
  }

  private static LoyaltyLedger ledgerAt(Instant now) {
    return new LoyaltyLedger(repo, Clock.fixed(now, ZoneOffset.UTC));
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + String.format("%08d", PHONE.incrementAndGet()))
        .query(Long.class)
        .single();
  }

  private static long balance(long userId) {
    return jdbc.sql("SELECT COALESCE((SELECT balance FROM points_account WHERE user_id = :u), 0)")
        .param("u", userId)
        .query(Long.class)
        .single();
  }

  private static long openLots(long userId) {
    return jdbc.sql("SELECT COALESCE(SUM(remaining), 0) FROM points_lot WHERE user_id = :u")
        .param("u", userId)
        .query(Long.class)
        .single();
  }

  @Test
  void spendDrawsOldestLotFirstAndNeverGoesNegative() {
    long user = newUser();
    tx.executeWithoutResult(s -> ledgerAt(T0).earn(user, "EARN_CHECKIN", "d1", 100));
    tx.executeWithoutResult(s -> ledgerAt(T0.plusSeconds(60)).earn(user, "EARN_CHECKIN", "d2", 50));

    tx.executeWithoutResult(s -> ledgerAt(T0.plusSeconds(120)).spend(user, "order:a", 120));

    assertThat(balance(user)).isEqualTo(30L);
    assertThat(openLots(user)).isEqualTo(30L);
    assertThatThrownBy(() -> tx.executeWithoutResult(s -> ledgerAt(T0).spend(user, "order:b", 31)))
        .isInstanceOf(ApiException.class);
    assertThat(balance(user)).isEqualTo(30L);
  }

  @Test
  void replayedSpendPostsNothing() {
    long user = newUser();
    tx.executeWithoutResult(s -> ledgerAt(T0).earn(user, "EARN_CHECKIN", "d1", 100));
    tx.executeWithoutResult(s -> ledgerAt(T0).spend(user, "order:x", 40));
    tx.executeWithoutResult(s -> ledgerAt(T0).spend(user, "order:x", 40));
    assertThat(balance(user)).isEqualTo(60L);
  }

  @Test
  void dueLotsExpireAndAreNotSpendable() {
    long user = newUser();
    tx.executeWithoutResult(s -> ledgerAt(T0).earn(user, "EARN_CHECKIN", "d1", 40));
    Instant later = T0.plusSeconds(13L * 31 * 24 * 3600);

    tx.executeWithoutResult(s -> ledgerAt(later).expireDue(user));

    assertThat(balance(user)).isZero();
    assertThat(openLots(user)).isZero();
    assertThatThrownBy(
            () -> tx.executeWithoutResult(s -> ledgerAt(later).spend(user, "order:e", 1)))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void expiringSoonCountsOnlyLotsEndingInTheWindowWithTheEarliestExpiry() {
    long user = newUser();
    tx.executeWithoutResult(s -> ledgerAt(T0).earn(user, "EARN_CHECKIN", "d-soon", 40));
    Instant expiresAt =
        jdbc.sql("SELECT MIN(expires_at) FROM points_lot WHERE user_id = :u")
            .param("u", user)
            .query((rs, n) -> rs.getTimestamp(1).toInstant())
            .single();
    LoyaltyQueryRepository queries = new LoyaltyQueryRepository(jdbc);

    var inWindow =
        queries.expiringBetween(
            user, expiresAt.minus(10, ChronoUnit.DAYS), expiresAt.plusSeconds(1));
    var afterWindow = queries.expiringBetween(user, expiresAt, expiresAt.plus(30, ChronoUnit.DAYS));

    assertThat(inWindow.points()).isEqualTo(40L);
    assertThat(inWindow.nextExpiryAt()).isEqualTo(expiresAt);
    assertThat(afterWindow.points()).isZero();
    assertThat(afterWindow.nextExpiryAt()).isNull();
  }
}
