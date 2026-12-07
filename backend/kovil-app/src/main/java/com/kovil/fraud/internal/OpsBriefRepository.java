package com.kovil.fraud.internal;

import com.kovil.fraud.api.FraudDtos.BriefView;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Aggregate reads for the owner brief. Order KPIs come from the ops materialized view. */
@Repository
class OpsBriefRepository {

  private static final String SNAPSHOT =
      """
      SELECT COALESCE((SELECT placed FROM mv_ops_order_daily WHERE day = :day), 0) AS placed,
             COALESCE((SELECT paid FROM mv_ops_order_daily WHERE day = :day), 0) AS paid,
             COALESCE((SELECT cancelled FROM mv_ops_order_daily WHERE day = :day), 0) AS cancelled,
             COALESCE((SELECT paid_gmv_krw FROM mv_ops_order_daily WHERE day = :day), 0) AS paid_gmv_krw,
             COUNT(*) AS assessed,
             COUNT(*) FILTER (WHERE action = 'REVIEW') AS review_required,
             COUNT(*) FILTER (WHERE action = 'BLOCK') AS blocked,
             (SELECT COUNT(*) FROM fraud_review WHERE status = 'OPEN') AS open_reviews
        FROM fraud_assessment
       WHERE (created_at AT TIME ZONE 'Asia/Seoul')::date = :day
      """;

  private static final String BRIEF_BY_DAY =
      "SELECT day, summary, source, created_at FROM ops_brief WHERE day = :day";

  private static final String INSERT_BRIEF =
      """
      INSERT INTO ops_brief (day, summary, source, prompt_hash)
      VALUES (:day, :summary, :source, :promptHash)
      ON CONFLICT (day) DO NOTHING
      """;

  private final JdbcClient jdbc;

  OpsBriefRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  KpiSnapshot snapshot(LocalDate day) {
    return jdbc.sql(SNAPSHOT)
        .param("day", day)
        .query(
            (rs, n) ->
                new KpiSnapshot(
                    day,
                    rs.getLong("placed"),
                    rs.getLong("paid"),
                    rs.getLong("cancelled"),
                    rs.getLong("paid_gmv_krw"),
                    rs.getLong("assessed"),
                    rs.getLong("review_required"),
                    rs.getLong("blocked"),
                    rs.getLong("open_reviews")))
        .single();
  }

  Optional<BriefView> brief(LocalDate day) {
    return jdbc.sql(BRIEF_BY_DAY)
        .param("day", day)
        .query(
            (rs, n) ->
                new BriefView(
                    rs.getObject("day", LocalDate.class).toString(),
                    rs.getString("summary"),
                    rs.getString("source"),
                    instant(rs.getTimestamp("created_at"))))
        .optional();
  }

  void insert(LocalDate day, String summary, String source, String promptHash) {
    jdbc.sql(INSERT_BRIEF)
        .param("day", day)
        .param("summary", summary)
        .param("source", source)
        .param("promptHash", promptHash)
        .update();
  }

  private static Instant instant(Timestamp ts) {
    return ts.toInstant();
  }
}
