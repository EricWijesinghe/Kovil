package com.kovil.console;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Cursor semantics and the recipient query against real Postgres. Needs Docker. */
class StaffUrgentAlertsIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static StaffUrgentAlerts alerts;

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
    alerts = new StaffUrgentAlerts(jdbc);
  }

  @Test
  void firstRunOnlySetsTheCursorThenEachNewItemIsAnnouncedOnce() {
    jdbc.sql("DELETE FROM staff_alert_cursor").update();
    Instant t0 = Instant.now().truncatedTo(ChronoUnit.MILLIS);
    assertThat(alerts.collect(t0)).isEmpty();

    long buyer = newUser();
    long seller = newUser();
    Instant breach = t0.plusSeconds(30);
    jdbc.sql(
            """
            INSERT INTO chat_thread (id, buyer_id, seller_id, delayed_at)
            VALUES (:id, :buyer, :seller, :at)
            """)
        .param("id", UUID.randomUUID())
        .param("buyer", buyer)
        .param("seller", seller)
        .param("at", java.sql.Timestamp.from(breach))
        .update();

    Instant t1 = t0.plusSeconds(60);
    assertThat(alerts.collect(t1))
        .hasValueSatisfying(a -> assertThat(a.delayedChats()).isEqualTo(1));
    assertThat(alerts.collect(t1.plusSeconds(60))).isEmpty();
  }

  @Test
  void recipientsAreActiveStaffOnly() {
    long staff = newUser();
    long customer = newUser();
    long suspended = newUser();
    jdbc.sql("INSERT INTO user_role (user_id, role) VALUES (:u, 'STAFF')")
        .param("u", staff)
        .update();
    jdbc.sql("INSERT INTO user_role (user_id, role) VALUES (:u, 'ADMIN')")
        .param("u", suspended)
        .update();
    jdbc.sql("UPDATE users SET status = 'SUSPENDED' WHERE id = :u").param("u", suspended).update();

    assertThat(alerts.recipients()).contains(staff).doesNotContain(customer, suspended);
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (public_id) VALUES (gen_random_uuid()) RETURNING id")
        .query(Long.class)
        .single();
  }
}
