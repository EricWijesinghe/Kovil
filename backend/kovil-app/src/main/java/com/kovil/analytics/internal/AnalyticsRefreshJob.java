package com.kovil.analytics.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Keeps KPI views fresh and partitions ahead of time. Views are fixed names, never user input. */
@Component
class AnalyticsRefreshJob {

  private static final List<String> VIEWS =
      List.of(
          "mv_seller_sales_daily",
          "mv_seller_traffic_daily",
          "mv_ops_order_daily",
          "mv_funnel_daily");
  private static final int PARTITIONS_AHEAD = 3;

  private final JdbcClient jdbc;

  AnalyticsRefreshJob(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @HeartbeatJob("analytics-refresh")
  @Scheduled(fixedDelayString = "${kovil.analytics.refresh-interval:PT15M}")
  void refreshViews() {
    for (String view : VIEWS) {
      jdbc.sql("REFRESH MATERIALIZED VIEW CONCURRENTLY " + view).update();
    }
  }

  @HeartbeatJob(value = "analytics-partition", maxLagMinutes = 1560)
  @Scheduled(cron = "${kovil.analytics.partition-cron:0 30 3 * * *}")
  void ensurePartitions() {
    jdbc.sql("SELECT analytics_ensure_partitions(:ahead)")
        .param("ahead", PARTITIONS_AHEAD)
        .query()
        .listOfRows();
  }
}
