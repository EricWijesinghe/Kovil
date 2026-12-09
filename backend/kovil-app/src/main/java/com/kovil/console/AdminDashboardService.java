package com.kovil.console;

import com.kovil.console.AdminDashboard.DailyPoint;
import com.kovil.console.AdminDashboard.Kpis;
import com.kovil.order.api.TrackingAnomalyApi;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only counts behind the console home. Each KPI is the open work an operator must clear; the
 * trend counts what arrived (or breached) per KST day over the last {@link #TREND_DAYS} days.
 */
@Service
public class AdminDashboardService {

  static final int TREND_DAYS = 14;
  private static final String ZONE = "Asia/Seoul";

  private final JdbcClient jdbc;
  private final TrackingAnomalyApi anomalies;

  public AdminDashboardService(JdbcClient jdbc, TrackingAnomalyApi anomalies) {
    this.jdbc = jdbc;
    this.anomalies = anomalies;
  }

  @Transactional(readOnly = true)
  public AdminDashboard view() {
    Kpis kpis =
        new Kpis(
            count("SELECT count(*) FROM chat_thread WHERE delayed_at IS NOT NULL"),
            count("SELECT count(*) FROM support_ticket WHERE status = 'OPEN'"),
            anomalies.flaggedOrderCount(),
            count(
                """
                SELECT count(DISTINCT r.post_id) FROM community_report r
                JOIN community_post p ON p.id = r.post_id WHERE p.status = 'VISIBLE'
                """),
            count(
                "SELECT count(*) FROM seller_application WHERE status IN ('REQUESTED','VERIFYING')"));
    return new AdminDashboard(kpis, trend());
  }

  private long count(String sql) {
    return jdbc.sql(sql).query(Long.class).single();
  }

  /** One row per KST day; days with no events come back as zero. */
  private List<DailyPoint> trend() {
    return jdbc.sql(
            """
            WITH days AS (
              SELECT d::date AS day FROM generate_series(
                (now() AT TIME ZONE 'Asia/Seoul')::date - (:span - 1),
                (now() AT TIME ZONE 'Asia/Seoul')::date, interval '1 day') AS d),
            delayed AS (
              SELECT (delayed_at AT TIME ZONE 'Asia/Seoul')::date AS day, count(*) AS n
              FROM chat_thread WHERE delayed_at >= now() - make_interval(days => :span) GROUP BY 1),
            help AS (
              SELECT (created_at AT TIME ZONE 'Asia/Seoul')::date AS day, count(*) AS n
              FROM support_ticket WHERE created_at >= now() - make_interval(days => :span) GROUP BY 1),
            reports AS (
              SELECT (created_at AT TIME ZONE 'Asia/Seoul')::date AS day, count(*) AS n
              FROM community_report WHERE created_at >= now() - make_interval(days => :span) GROUP BY 1),
            apps AS (
              SELECT (submitted_at AT TIME ZONE 'Asia/Seoul')::date AS day, count(*) AS n
              FROM seller_application WHERE submitted_at >= now() - make_interval(days => :span) GROUP BY 1)
            SELECT days.day,
                   coalesce(delayed.n, 0) AS delayed,
                   coalesce(help.n, 0) AS help,
                   coalesce(reports.n, 0) AS reports,
                   coalesce(apps.n, 0) AS apps
            FROM days
            LEFT JOIN delayed ON delayed.day = days.day
            LEFT JOIN help ON help.day = days.day
            LEFT JOIN reports ON reports.day = days.day
            LEFT JOIN apps ON apps.day = days.day
            ORDER BY days.day
            """)
        .param("span", TREND_DAYS)
        .query(AdminDashboardService::point)
        .list();
  }

  private static DailyPoint point(ResultSet rs, int row) throws SQLException {
    return new DailyPoint(
        rs.getObject("day", LocalDate.class),
        rs.getLong("delayed"),
        rs.getLong("help"),
        rs.getLong("reports"),
        rs.getLong("apps"));
  }
}
