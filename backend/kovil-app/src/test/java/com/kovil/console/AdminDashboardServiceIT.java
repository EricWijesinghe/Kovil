package com.kovil.console;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.order.api.TrackingAnomalyApi;
import com.kovil.order.api.TrackingAnomalyType;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.Map;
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
  // Postgres is shared across ITs, so assert deltas from the pre-seed snapshot.
  private static AdminDashboard baseline;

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
    TrackingAnomalyApi anomalies = mock(TrackingAnomalyApi.class);
    when(anomalies.flaggedOrderCount()).thenReturn(3L);
    when(anomalies.itemCountsByType()).thenReturn(Map.of(TrackingAnomalyType.MISSING_ENTRY, 2L));
    service = new AdminDashboardService(jdbc, anomalies);
    baseline = service.view();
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
    jdbc.sql(
            """
            INSERT INTO community_post (author_id, kind, body, status)
            VALUES (:author, 'OOTD', 'hidden by reports', 'HIDDEN')
            """)
        .param("author", buyer)
        .update();
  }

  @Test
  void countsOpenWorkAndReturnsFourteenDayTrend() {
    AdminDashboard view = service.view();

    assertThat(view.kpis().delayedReplyChats() - baseline.kpis().delayedReplyChats()).isEqualTo(1);
    assertThat(view.kpis().helpRequests() - baseline.kpis().helpRequests()).isEqualTo(1);
    assertThat(view.kpis().trackingAnomalies()).isEqualTo(3);
    assertThat(view.kpis().reportedPosts()).isEqualTo(baseline.kpis().reportedPosts());
    assertThat(view.kpis().sellerApplications()).isEqualTo(baseline.kpis().sellerApplications());
    assertThat(view.trend()).hasSize(AdminDashboardService.TREND_DAYS);
    int last = view.trend().size() - 1;
    assertThat(view.trend().get(last).helpRequests() - baseline.trend().get(last).helpRequests())
        .isEqualTo(1);
    assertThat(view.trend().get(0).helpRequests()).isZero();
  }

  @Test
  void reportsItemsByCategoryHiddenPostsAndNewCustomers() {
    AdminDashboard view = service.view();
    AdminDashboard.Kpis kpis = view.kpis();

    assertThat(kpis.trackingMissingEntry()).isEqualTo(2);
    assertThat(kpis.trackingNotCollected()).isZero();
    assertThat(kpis.trackingOther()).isZero();
    assertThat(kpis.autoHiddenPosts() - baseline.kpis().autoHiddenPosts()).isEqualTo(1);
    assertThat(kpis.rejectionAppeals()).isEqualTo(baseline.kpis().rejectionAppeals());
    assertThat(kpis.productsReviewedPct()).isBetween(0, 100);
    assertThat(kpis.productsTouchedToday()).isGreaterThanOrEqualTo(kpis.productsToday());

    AdminDashboard.Commerce commerce = view.commerce();
    assertThat(commerce.sales()).hasSize(AdminDashboardService.TREND_DAYS);
    assertThat(commerce.signups()).hasSize(AdminDashboardService.TREND_DAYS);
    int last = commerce.signups().size() - 1;
    assertThat(
            commerce.signups().get(last).newCustomers()
                - baseline.commerce().signups().get(last).newCustomers())
        .isEqualTo(2);
    assertThat(commerce.domesticCardPct() + commerce.overseasCardPct() + commerce.transferPct())
        .isBetween(0, 300);
    assertThat(commerce.surveyCompletePct()).isBetween(0, 100);
    assertThat(commerce.firstPurchasePct()).isBetween(0, 100);
  }

  private static long newUser(JdbcClient jdbc) {
    return jdbc.sql("INSERT INTO users (public_id) VALUES (gen_random_uuid()) RETURNING id")
        .query(Long.class)
        .single();
  }
}
