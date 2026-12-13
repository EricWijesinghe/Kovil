package com.kovil.console;

import com.kovil.console.AdminDashboard.Commerce;
import com.kovil.console.AdminDashboard.DailyPoint;
import com.kovil.console.AdminDashboard.Kpis;
import com.kovil.console.AdminDashboard.SalesDay;
import com.kovil.console.AdminDashboard.SignupDay;
import com.kovil.order.api.TrackingAnomalyApi;
import com.kovil.order.api.TrackingAnomalyType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only counts behind the console home. Each KPI is the open work an operator must clear; the
 * trend counts what arrived (or breached) per KST day over the last {@link #TREND_DAYS} days, and
 * the commerce series add paid GMV, the payment-channel split and the sign-up funnel.
 */
@Service
public class AdminDashboardService {

  static final int TREND_DAYS = 14;
  private static final String ZONE = "Asia/Seoul";

  /** Start of the current KST day as a timestamptz. */
  private static final String TODAY_START =
      "(date_trunc('day', now() AT TIME ZONE 'Asia/Seoul') AT TIME ZONE 'Asia/Seoul')";

  /** Orders that count as paid revenue; PENDING_PAYMENT, CANCELLED and REFUNDED do not. */
  private static final String PAID_ORDERS =
      """
      WITH paid AS (
        SELECT (o.paid_at AT TIME ZONE 'Asia/Seoul')::date AS day, o.total_krw,
               CASE WHEN p.id IS NULL THEN 'NONE'
                    WHEN p.method IN ('VBANK','TRANSFER') THEN 'TRANSFER'
                    WHEN COALESCE(p.is_domestic_card, TRUE) THEN 'DOMESTIC'
                    ELSE 'OVERSEAS' END AS channel
        FROM orders o
        LEFT JOIN payment_intent i ON i.order_id = o.id
        LEFT JOIN payment p ON p.intent_id = i.id AND p.status = 'APPROVED'
        WHERE o.paid_at IS NOT NULL
          AND o.paid_at >= now() - make_interval(days => :span)
          AND o.status NOT IN ('PENDING_PAYMENT','CANCELLED','REFUNDED'))
      """;

  private final JdbcClient jdbc;
  private final TrackingAnomalyApi anomalies;

  public AdminDashboardService(JdbcClient jdbc, TrackingAnomalyApi anomalies) {
    this.jdbc = jdbc;
    this.anomalies = anomalies;
  }

  @Transactional(readOnly = true)
  public AdminDashboard view() {
    return new AdminDashboard(kpis(), trend(), commerce());
  }

  private Kpis kpis() {
    Map<TrackingAnomalyType, Long> items = anomalies.itemCountsByType();
    long[] reviewed = productReview();
    return new Kpis(
        count("SELECT count(*) FROM chat_thread WHERE delayed_at IS NOT NULL"),
        count("SELECT count(*) FROM support_ticket WHERE status = 'OPEN'"),
        anomalies.flaggedOrderCount(),
        count(
            """
            SELECT count(DISTINCT r.post_id) FROM community_report r
            JOIN community_post p ON p.id = r.post_id WHERE p.status = 'VISIBLE'
            """),
        count("SELECT count(*) FROM seller_application WHERE status IN ('REQUESTED','VERIFYING')"),
        count("SELECT count(*) FROM products WHERE created_at >= " + TODAY_START),
        count(
            "SELECT count(*) FROM products WHERE created_at >= "
                + TODAY_START
                + " OR updated_at >= "
                + TODAY_START),
        reviewed[1] == 0 ? 0 : (int) (reviewed[0] * 100 / reviewed[1]),
        count("SELECT count(*) FROM community_post WHERE status = 'HIDDEN'"),
        items.getOrDefault(TrackingAnomalyType.MISSING_ENTRY, 0L),
        items.getOrDefault(TrackingAnomalyType.NOT_COLLECTED_48H, 0L),
        items.getOrDefault(TrackingAnomalyType.DELIVERED_NO_COLLECTION, 0L)
            + items.getOrDefault(TrackingAnomalyType.DUPLICATE_TRACKING, 0L),
        count(
            "SELECT count(*) FROM return_request"
                + " WHERE status = 'REJECTED' AND help_requested_at IS NOT NULL"));
  }

  private long count(String sql) {
    return jdbc.sql(sql).query(Long.class).single();
  }

  /** [reviewed, total] for products created today. */
  private long[] productReview() {
    return jdbc.sql(
            "SELECT count(*) FILTER (WHERE reviewed_at IS NOT NULL) AS reviewed, count(*) AS total"
                + " FROM products WHERE created_at >= "
                + TODAY_START)
        .query((rs, row) -> new long[] {rs.getLong("reviewed"), rs.getLong("total")})
        .single();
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

  private Commerce commerce() {
    List<LocalDate> days = windowDays();
    Map<LocalDate, Long> sales = salesByDay();
    Map<LocalDate, Long> signups = signupsByDay();
    Map<String, Long> channels = channelTotals();
    long channelTotal = channels.values().stream().mapToLong(Long::longValue).sum();
    long[] funnel = signupFunnel();
    return new Commerce(
        days.stream().map(d -> new SalesDay(d, sales.getOrDefault(d, 0L))).toList(),
        share(channels.getOrDefault("DOMESTIC", 0L), channelTotal),
        share(channels.getOrDefault("OVERSEAS", 0L), channelTotal),
        share(channels.getOrDefault("TRANSFER", 0L), channelTotal),
        days.stream().map(d -> new SignupDay(d, signups.getOrDefault(d, 0L))).toList(),
        share(funnel[1], funnel[0]),
        share(funnel[2], funnel[0]));
  }

  /** The window's KST days, oldest first, ending today. */
  private static List<LocalDate> windowDays() {
    LocalDate today = LocalDate.now(ZoneId.of(ZONE));
    return IntStream.rangeClosed(0, TREND_DAYS - 1)
        .mapToObj(i -> today.minusDays(TREND_DAYS - 1L - i))
        .toList();
  }

  private Map<LocalDate, Long> salesByDay() {
    return dayTotals(PAID_ORDERS + "SELECT day AS d, sum(total_krw) AS n FROM paid GROUP BY day");
  }

  private Map<LocalDate, Long> signupsByDay() {
    return dayTotals(
        """
        SELECT (created_at AT TIME ZONE 'Asia/Seoul')::date AS d, count(*) AS n
        FROM users WHERE role = 'CUSTOMER' AND created_at >= now() - make_interval(days => :span)
        GROUP BY 1
        """);
  }

  private Map<LocalDate, Long> dayTotals(String sql) {
    Map<LocalDate, Long> totals = new HashMap<>();
    jdbc.sql(sql)
        .param("span", TREND_DAYS)
        .query(
            (rs, row) -> {
              totals.put(rs.getObject("d", LocalDate.class), rs.getLong("n"));
              return null;
            })
        .list();
    return totals;
  }

  /** Paid GMV per payment channel over the window (NONE excluded: no approved payment row). */
  private Map<String, Long> channelTotals() {
    Map<String, Long> totals = new HashMap<>();
    jdbc.sql(
            PAID_ORDERS
                + """
                SELECT channel AS k, sum(total_krw) AS n FROM paid
                WHERE channel <> 'NONE' GROUP BY channel
                """)
        .param("span", TREND_DAYS)
        .query(
            (rs, row) -> {
              totals.put(rs.getString("k"), rs.getLong("n"));
              return null;
            })
        .list();
    return totals;
  }

  /** [new customers, surveyed, first purchase] for customers created in the window. */
  private long[] signupFunnel() {
    return jdbc.sql(
            """
            SELECT count(*) AS total,
                   count(*) FILTER (WHERE EXISTS (
                     SELECT 1 FROM style_survey s WHERE s.user_id = u.id)) AS surveyed,
                   count(*) FILTER (WHERE EXISTS (
                     SELECT 1 FROM orders o WHERE o.buyer_id = u.id AND o.paid_at IS NOT NULL
                       AND o.status NOT IN ('PENDING_PAYMENT','CANCELLED','REFUNDED'))) AS purchased
            FROM users u
            WHERE u.role = 'CUSTOMER' AND u.created_at >= now() - make_interval(days => :span)
            """)
        .param("span", TREND_DAYS)
        .query(
            (rs, row) ->
                new long[] {rs.getLong("total"), rs.getLong("surveyed"), rs.getLong("purchased")})
        .single();
  }

  private static int share(long part, long whole) {
    return whole == 0 ? 0 : (int) (part * 100 / whole);
  }
}
