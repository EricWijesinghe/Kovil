package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.internal.WebPushSubscriptionRepository.Subscription;
import com.kovil.testing.PostgresIntegrationTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). A browser endpoint belongs to the last account that subscribed on it. */
class WebPushSubscriptionRepositoryIntegrationTest extends PostgresIntegrationTest {

  private static final String ENDPOINT = "https://fcm.googleapis.com/fcm/send/it-1";

  private static JdbcClient jdbc;
  private static WebPushSubscriptionRepository subs;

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
    subs = new WebPushSubscriptionRepository(jdbc);
  }

  @Test
  void liveEndpointMovesOnlyWithTheSameBrowserKeys() {
    long alice = newUser();
    long bob = newUser();
    long id = subs.upsert(alice, ENDPOINT, "k1", "a1", "en").orElseThrow();

    assertThat(subs.upsert(bob, ENDPOINT, "k2", "a2", null)).isEmpty();
    assertThat(subs.activeFor(alice)).extracting(Subscription::id).containsExactly(id);

    assertThat(subs.upsert(bob, ENDPOINT, "k1", "a1", null)).contains(id);
    assertThat(subs.activeFor(alice)).isEmpty();
  }

  @Test
  void revokeIsScopedToOwnerAndFreesTheEndpoint() {
    String endpoint = ENDPOINT + "-2";
    long alice = newUser();
    long bob = newUser();
    long id = subs.upsert(alice, endpoint, "k1", "a1", "en").orElseThrow();

    subs.revoke(bob, id);
    assertThat(subs.activeFor(alice)).hasSize(1);
    subs.revoke(alice, id);
    assertThat(subs.upsert(bob, endpoint, "k3", "a3", "ko")).contains(id);
    assertThat(subs.activeFor(bob)).extracting(Subscription::p256dh).containsExactly("k3");

    subs.revokeById(id);
    assertThat(subs.activeFor(bob)).isEmpty();
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }
}
