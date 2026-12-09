package com.kovil.analytics.internal;

import com.kovil.analytics.api.AnalyticsDtos.FunnelStep;
import com.kovil.analytics.api.AnalyticsDtos.OpsDay;
import com.kovil.analytics.api.AnalyticsDtos.SellerDay;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads only the materialized views; the raw partitioned table is never scanned by dashboards. */
@Repository
class KpiRepository {

  private static final String ADMIN_COUNTS =
      """
      SELECT (SELECT count(*) FROM products WHERE status = 'PENDING_REVIEW') AS pending_products,
             (SELECT count(*) FROM products WHERE status = 'LIVE') AS live_products,
             (SELECT count(*) FROM seller_application WHERE status IN ('REQUESTED', 'VERIFYING'))
               AS pending_sellers,
             (SELECT count(*) FROM users WHERE status = 'ACTIVE') AS active_users,
             (SELECT count(*) FROM users WHERE created_at >= :since) AS new_signups
      """;

  private static final String SELLER_DAILY =
      """
      SELECT COALESCE(s.day, t.day) AS day,
             COALESCE(s.orders, 0) AS orders, COALESCE(s.gmv_krw, 0) AS gmv_krw,
             COALESCE(t.product_views, 0) AS product_views, COALESCE(t.add_to_carts, 0) AS add_to_carts
        FROM (SELECT * FROM mv_seller_sales_daily
               WHERE seller_id = :sellerId AND day BETWEEN :from AND :to) s
        FULL JOIN (SELECT * FROM mv_seller_traffic_daily
               WHERE seller_id = :sellerId AND day BETWEEN :from AND :to) t ON t.day = s.day
       ORDER BY 1
      """;

  // shortcut: sessions are summed per day, so a visitor active on two days counts twice; exact
  // distinct needs raw scans.
  private static final String FUNNEL_TOTALS =
      """
      SELECT event_type, SUM(events) AS events, SUM(sessions) AS sessions
        FROM mv_funnel_daily
       WHERE day BETWEEN :from AND :to
       GROUP BY event_type
      """;

  private static final String OPS_DAILY =
      """
      SELECT day, placed, paid, cancelled, paid_gmv_krw
        FROM mv_ops_order_daily
       WHERE day BETWEEN :from AND :to
       ORDER BY day
      """;

  private final JdbcClient jdbc;

  KpiRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<SellerDay> sellerDaily(long sellerId, DateRange range) {
    return jdbc.sql(SELLER_DAILY)
        .param("sellerId", sellerId)
        .param("from", range.from())
        .param("to", range.to())
        .query(
            (rs, n) ->
                new SellerDay(
                    rs.getObject("day", LocalDate.class),
                    rs.getLong("orders"),
                    rs.getLong("gmv_krw"),
                    rs.getLong("product_views"),
                    rs.getLong("add_to_carts")))
        .list();
  }

  List<FunnelStep> funnelTotals(DateRange range) {
    return jdbc.sql(FUNNEL_TOTALS)
        .param("from", range.from())
        .param("to", range.to())
        .query(
            (rs, n) ->
                new FunnelStep(
                    rs.getString("event_type"), rs.getLong("events"), rs.getLong("sessions")))
        .list();
  }

  /** One row of staff dashboard counts; the signup window starts at {@code since}. */
  record AdminCounts(
      long pendingProducts,
      long liveProducts,
      long pendingSellers,
      long activeUsers,
      long newSignups) {}

  AdminCounts adminCounts(Instant since) {
    return jdbc.sql(ADMIN_COUNTS)
        .param("since", Timestamp.from(since))
        .query(
            (rs, n) ->
                new AdminCounts(
                    rs.getLong("pending_products"),
                    rs.getLong("live_products"),
                    rs.getLong("pending_sellers"),
                    rs.getLong("active_users"),
                    rs.getLong("new_signups")))
        .single();
  }

  List<OpsDay> opsDaily(DateRange range) {
    return jdbc.sql(OPS_DAILY)
        .param("from", range.from())
        .param("to", range.to())
        .query(
            (rs, n) ->
                new OpsDay(
                    rs.getObject("day", LocalDate.class),
                    rs.getLong("placed"),
                    rs.getLong("paid"),
                    rs.getLong("cancelled"),
                    rs.getLong("paid_gmv_krw")))
        .list();
  }
}
