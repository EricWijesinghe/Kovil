package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.internal.DeviceTokenRepository.DeviceToken;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Token ownership is scoped by user; tickets map back to tokens. */
class DeviceTokenRepositoryIntegrationTest extends PostgresIntegrationTest {

  private static final String TOKEN = "ExponentPushToken[it-token-1]";

  private static JdbcClient jdbc;
  private static DeviceTokenRepository devices;

  @BeforeAll
  static void migrateAndWire() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    devices = new DeviceTokenRepository(jdbc);
  }

  @Test
  void upsertReownsTokenAndRevokeIsScopedToOwner() {
    long alice = newUser();
    long bob = newUser();
    long id = devices.upsert(alice, "IOS", TOKEN, "ko");

    assertThat(devices.upsert(bob, "IOS", TOKEN, null)).isEqualTo(id);
    devices.revoke(alice, id);
    assertThat(devices.activeFor(bob)).extracting(DeviceToken::id).containsExactly(id);

    devices.revoke(bob, id);
    assertThat(devices.activeFor(bob)).isEmpty();
  }

  @Test
  void ticketsRoundTripAndDeleteOnceReceiptIsFinal() {
    long user = newUser();
    long id = devices.upsert(user, "ANDROID", "ExpoPushToken[it-token-2]", "en");
    devices.recordTicket(id, "ticket-it-1");
    devices.recordTicket(id, "ticket-it-1");

    List<DeviceTokenRepository.PendingTicket> due =
        devices.pendingTickets(Instant.now().plusSeconds(60), 10);
    assertThat(due)
        .extracting(DeviceTokenRepository.PendingTicket::ticketId)
        .contains("ticket-it-1");

    devices.deleteTickets(List.of("ticket-it-1"));
    assertThat(devices.pendingTickets(Instant.now().plusSeconds(60), 10))
        .extracting(DeviceTokenRepository.PendingTicket::ticketId)
        .doesNotContain("ticket-it-1");
  }

  @Test
  void rejectsMalformedExpoTokenAtTheDatabase() {
    long user = newUser();

    org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> devices.upsert(user, "IOS", "not-a-token", "ko"))
        .isInstanceOf(RuntimeException.class);
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }
}
