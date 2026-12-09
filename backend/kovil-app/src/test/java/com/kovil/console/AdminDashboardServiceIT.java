package com.kovil.console;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.order.api.TrackingAnomalyApi;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Runs every dashboard count and the 14-day trend against real Postgres. Needs Docker. */
class AdminDashboardServiceIT extends PostgresIntegrationTest {

  private static AdminDashboardService service;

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
    JdbcClient jdbc = JdbcClient.create(ds);
    long buyer = newUser(jdbc);
    long seller = newUser(jdbc);
    jdbc.sql(
            """
            INSERT INTO chat_thread (id, buyer_id, seller_id, delayed_at)
            VALUES (:id, :buyer, :seller, now() - interval '1 hour')
            """)
        .param("id", UUID.randomUUID())
        .param("buyer", buyer)
        .param("seller", seller)
        .update();
    jdbc.sql("INSERT INTO support_ticket (id, user_id, summary) VALUES (:id, :user, 'help')")
        .param("id", UUID.randomUUID())
        .param("user", buyer)
        .update();
    TrackingAnomalyApi anomalies = mock(TrackingAnomalyApi.class);
    when(anomalies.flaggedOrderCount()).thenReturn(3L);
    service = new AdminDashboardService(jdbc, anomalies);
  }

  @Test
  void countsOpenWorkAndReturnsFourteenDayTrend() {
    AdminDashboard view = service.view();

    assertThat(view.kpis().delayedReplyChats()).isEqualTo(1);
    assertThat(view.kpis().helpRequests()).isEqualTo(1);
    assertThat(view.kpis().trackingAnomalies()).isEqualTo(3);
    assertThat(view.kpis().reportedPosts()).isZero();
    assertThat(view.kpis().sellerApplications()).isZero();
    assertThat(view.trend()).hasSize(AdminDashboardService.TREND_DAYS);
    assertThat(view.trend().get(view.trend().size() - 1).helpRequests()).isEqualTo(1);
    assertThat(view.trend().get(0).helpRequests()).isZero();
  }

  private static long newUser(JdbcClient jdbc) {
    return jdbc.sql("INSERT INTO users (public_id) VALUES (gen_random_uuid()) RETURNING id")
        .query(Long.class)
        .single();
  }
}
