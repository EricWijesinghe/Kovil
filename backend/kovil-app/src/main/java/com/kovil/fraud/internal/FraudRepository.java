package com.kovil.fraud.internal;

import com.kovil.fraud.api.FraudAction;
import com.kovil.fraud.api.FraudDtos.AssessmentView;
import com.kovil.fraud.api.FraudDtos.ReviewView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Fraud reads and writes. Every query is parameterized; the signal table holds hashes only. */
@Repository
class FraudRepository {

  private static final String ORDER_FACTS =
      """
      SELECT o.buyer_id, o.total_krw,
             EXTRACT(DAY FROM now() - u.created_at)::bigint AS account_age_days,
             (SELECT COUNT(*) FROM orders x
               WHERE x.buyer_id = o.buyer_id AND x.id <> o.id
                 AND x.created_at > now() - interval '1 hour') AS orders_last_hour,
             (SELECT COUNT(*) FROM orders x
               WHERE x.buyer_id = o.buyer_id AND x.discount_krw > 0
                 AND x.created_at > now() - interval '30 days') AS coupon_uses_30d
        FROM orders o
        JOIN users u ON u.id = o.buyer_id
       WHERE o.id = :orderId
      """;

  private static final String OTHER_BUYERS_BY_DEVICE =
      """
      SELECT COUNT(DISTINCT buyer_id) FROM fraud_signal
       WHERE device_hash = :hash AND buyer_id <> :buyerId AND created_at > now() - interval '30 days'
      """;

  private static final String OTHER_BUYERS_BY_IP =
      """
      SELECT COUNT(DISTINCT buyer_id) FROM fraud_signal
       WHERE ip_hash = :hash AND buyer_id <> :buyerId AND created_at > now() - interval '30 days'
      """;

  private static final String INSERT_SIGNAL =
      """
      INSERT INTO fraud_signal (id, order_id, buyer_id, device_hash, ip_hash, ip_country, billing_country)
      VALUES (:id, :orderId, :buyerId, :deviceHash, :ipHash, :ipCountry, :billingCountry)
      """;

  private static final String INSERT_ASSESSMENT =
      """
      INSERT INTO fraud_assessment (id, order_id, buyer_id, risk_score, action, signals)
      VALUES (:id, :orderId, :buyerId, :score, :action, :signals)
      ON CONFLICT (order_id) DO NOTHING
      """;

  private static final String ASSESSMENT_BY_ORDER =
      """
      SELECT id, order_id, risk_score, action, signals, created_at
        FROM fraud_assessment WHERE order_id = :orderId
      """;

  private static final String INSERT_REVIEW =
      """
      INSERT INTO fraud_review (id, assessment_id) VALUES (:id, :assessmentId)
      ON CONFLICT (assessment_id) DO NOTHING
      """;

  private static final String REVIEW_COLUMNS =
      """
      SELECT r.id, r.assessment_id, a.order_id, a.risk_score, a.action, r.status, r.created_at, r.decided_at
        FROM fraud_review r JOIN fraud_assessment a ON a.id = r.assessment_id
      """;

  private final JdbcClient jdbc;

  FraudRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<OrderRow> orderRow(UUID orderId) {
    return jdbc.sql(ORDER_FACTS)
        .param("orderId", orderId)
        .query(
            (rs, n) ->
                new OrderRow(
                    orderId,
                    rs.getLong("buyer_id"),
                    rs.getLong("total_krw"),
                    rs.getLong("account_age_days"),
                    rs.getLong("orders_last_hour"),
                    rs.getLong("coupon_uses_30d")))
        .optional();
  }

  long countOtherBuyersByDevice(String deviceHash, long buyerId) {
    return countOtherBuyers(OTHER_BUYERS_BY_DEVICE, deviceHash, buyerId);
  }

  long countOtherBuyersByIp(String ipHash, long buyerId) {
    return countOtherBuyers(OTHER_BUYERS_BY_IP, ipHash, buyerId);
  }

  private long countOtherBuyers(String sql, String hash, long buyerId) {
    return jdbc.sql(sql).param("hash", hash).param("buyerId", buyerId).query(Long.class).single();
  }

  void insertSignal(
      UUID orderId,
      long buyerId,
      String deviceHash,
      String ipHash,
      String ipCountry,
      String billingCountry) {
    jdbc.sql(INSERT_SIGNAL)
        .param("id", UUID.randomUUID())
        .param("orderId", orderId)
        .param("buyerId", buyerId)
        .param("deviceHash", deviceHash)
        .param("ipHash", ipHash)
        .param("ipCountry", ipCountry)
        .param("billingCountry", billingCountry)
        .update();
  }

  /** Returns 1 if inserted, 0 if an assessment already exists for the order. */
  int insertAssessment(UUID id, UUID orderId, long buyerId, RiskResult result) {
    return jdbc.sql(INSERT_ASSESSMENT)
        .param("id", id)
        .param("orderId", orderId)
        .param("buyerId", buyerId)
        .param("score", result.score())
        .param("action", result.action().name())
        .param("signals", result.signals().toArray(String[]::new))
        .update();
  }

  Optional<AssessmentView> assessmentByOrder(UUID orderId) {
    return jdbc.sql(ASSESSMENT_BY_ORDER)
        .param("orderId", orderId)
        .query((rs, n) -> toAssessment(rs))
        .optional();
  }

  void insertReview(UUID id, UUID assessmentId) {
    jdbc.sql(INSERT_REVIEW).param("id", id).param("assessmentId", assessmentId).update();
  }

  List<ReviewView> listReviews(String status, int limit) {
    return jdbc.sql(
            REVIEW_COLUMNS
                + " WHERE (CAST(:status AS text) IS NULL OR r.status = CAST(:status AS text))"
                + " ORDER BY r.created_at DESC LIMIT :limit")
        .param("status", status)
        .param("limit", limit)
        .query((rs, n) -> toReview(rs))
        .list();
  }

  Optional<ReviewView> review(UUID id) {
    return jdbc.sql(REVIEW_COLUMNS + " WHERE r.id = :id")
        .param("id", id)
        .query((rs, n) -> toReview(rs))
        .optional();
  }

  /** Conditional update: only an OPEN item can be decided. Returns 0 if it was not open. */
  int decide(UUID id, String status, UUID decidedBy, String note) {
    return jdbc.sql(
            """
            UPDATE fraud_review SET status = :status, decided_by = :by, decided_at = now(), note = :note
             WHERE id = :id AND status = 'OPEN'
            """)
        .param("id", id)
        .param("status", status)
        .param("by", decidedBy)
        .param("note", note)
        .update();
  }

  private static AssessmentView toAssessment(ResultSet rs) throws SQLException {
    return new AssessmentView(
        rs.getObject("id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getInt("risk_score"),
        FraudAction.valueOf(rs.getString("action")),
        List.of((String[]) rs.getArray("signals").getArray()),
        instant(rs.getTimestamp("created_at")));
  }

  private static ReviewView toReview(ResultSet rs) throws SQLException {
    return new ReviewView(
        rs.getObject("id", UUID.class),
        rs.getObject("assessment_id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getInt("risk_score"),
        FraudAction.valueOf(rs.getString("action")),
        rs.getString("status"),
        instant(rs.getTimestamp("created_at")),
        instant(rs.getTimestamp("decided_at")));
  }

  private static Instant instant(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }
}
