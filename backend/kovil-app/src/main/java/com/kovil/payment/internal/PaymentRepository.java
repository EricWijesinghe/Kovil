package com.kovil.payment.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for payment_intent and payment. State changes are guarded so replays affect zero rows. */
@Repository
class PaymentRepository {

  private static final String INTENT_COLUMNS =
      "id, order_id, buyer_id, amount_krw, state, expires_at";
  private static final String PAYMENT_COLUMNS =
      "id, intent_id, toss_payment_key, amount_krw, status, method, approved_at";

  private final JdbcClient jdbc;

  PaymentRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  record Intent(
      UUID id, UUID orderId, long buyerId, long amountKrw, String state, Instant expiresAt) {}

  record Payment(
      UUID id,
      UUID intentId,
      String tossPaymentKey,
      long amountKrw,
      String status,
      String method,
      Instant approvedAt) {}

  Optional<Intent> findIntentByOrder(UUID orderId) {
    return jdbc.sql("SELECT " + INTENT_COLUMNS + " FROM payment_intent WHERE order_id = :o")
        .param("o", orderId)
        .query((rs, n) -> toIntent(rs))
        .optional();
  }

  void insertIntent(UUID id, UUID orderId, long buyerId, long amountKrw, Instant expiresAt) {
    jdbc.sql(
            """
            INSERT INTO payment_intent (id, order_id, buyer_id, amount_krw, expires_at)
            VALUES (:id, :o, :b, :a, :e)
            ON CONFLICT (order_id) DO NOTHING
            """)
        .param("id", id)
        .param("o", orderId)
        .param("b", buyerId)
        .param("a", amountKrw)
        .param("e", Timestamp.from(expiresAt))
        .update();
  }

  /** CREATED to CONFIRMING. Only one caller wins; the rest see zero rows. */
  boolean claimIntent(UUID id) {
    return update(
            "UPDATE payment_intent SET state = 'CONFIRMING', updated_at = now()"
                + " WHERE id = :id AND state = 'CREATED' AND expires_at > now()",
            id)
        == 1;
  }

  boolean markIntentConfirmed(UUID id, String paymentKey) {
    return jdbc.sql(
                """
            UPDATE payment_intent SET state = 'CONFIRMED', toss_payment_key = :k, updated_at = now()
             WHERE id = :id AND state IN ('CREATED', 'CONFIRMING')
            """)
            .param("k", paymentKey)
            .param("id", id)
            .update()
        == 1;
  }

  boolean markIntentFailed(UUID id, String code) {
    return jdbc.sql(
                """
            UPDATE payment_intent SET state = 'FAILED', failure_code = :c, updated_at = now()
             WHERE id = :id AND state IN ('CREATED', 'CONFIRMING')
            """)
            .param("c", code)
            .param("id", id)
            .update()
        == 1;
  }

  /** Expires up to limit CREATED intents past their deadline. Returns rows changed. */
  int expireStaleIntents(int limit) {
    return jdbc.sql(
            "UPDATE payment_intent SET state = 'EXPIRED', updated_at = now()"
                + " WHERE id IN (SELECT id FROM payment_intent WHERE state = 'CREATED'"
                + " AND expires_at <= now() ORDER BY expires_at LIMIT :limit)")
        .param("limit", limit)
        .update();
  }

  boolean markIntentExpired(UUID id) {
    return update(
            "UPDATE payment_intent SET state = 'EXPIRED', updated_at = now()"
                + " WHERE id = :id AND state = 'CREATED'",
            id)
        == 1;
  }

  Optional<String> stateOf(UUID id) {
    return jdbc.sql("SELECT state FROM payment_intent WHERE id = :id")
        .param("id", id)
        .query(String.class)
        .optional();
  }

  Optional<Payment> findPaymentByIntent(UUID intentId) {
    return jdbc.sql("SELECT " + PAYMENT_COLUMNS + " FROM payment WHERE intent_id = :i")
        .param("i", intentId)
        .query((rs, n) -> toPayment(rs))
        .optional();
  }

  /** Returns false when a row with this Toss payment key already exists (replay). */
  boolean insertPayment(Payment p) {
    return jdbc.sql(
                """
            INSERT INTO payment (id, intent_id, toss_payment_key, amount_krw, status, method, approved_at)
            VALUES (:id, :i, :k, :a, 'APPROVED', :m, :t)
            ON CONFLICT DO NOTHING
            """)
            .param("id", p.id())
            .param("i", p.intentId())
            .param("k", p.tossPaymentKey())
            .param("a", p.amountKrw())
            .param("m", p.method())
            .param("t", p.approvedAt() == null ? null : Timestamp.from(p.approvedAt()))
            .update()
        == 1;
  }

  boolean markPaymentCanceled(UUID paymentId) {
    return update(
            "UPDATE payment SET status = 'CANCELED', canceled_at = now()"
                + " WHERE id = :id AND status = 'APPROVED'",
            paymentId)
        == 1;
  }

  /**
   * Locks the APPROVED payment row and returns its unrefunded amount; empty when not APPROVED. Must
   * run inside a transaction, or the lock is released immediately.
   */
  Optional<Long> lockRemainingKrw(UUID paymentId) {
    return jdbc.sql(
            """
            SELECT amount_krw - refunded_krw FROM payment
             WHERE id = :id AND status = 'APPROVED' FOR UPDATE\
            """)
        .param("id", paymentId)
        .query(Long.class)
        .optional();
  }

  /** Returns false when this refund key was already recorded (replay). */
  boolean insertRefundIfAbsent(UUID refundKey, UUID paymentId, long amountKrw) {
    return jdbc.sql(
                """
            INSERT INTO payment_refund (id, payment_id, amount_krw)
            VALUES (:id, :p, :a)
            ON CONFLICT (id) DO NOTHING
            """)
            .param("id", refundKey)
            .param("p", paymentId)
            .param("a", amountKrw)
            .update()
        == 1;
  }

  /**
   * Adds amountKrw to refunded_krw only while the total stays within the captured amount. The row
   * lock taken by this UPDATE serializes concurrent refunds on the same payment.
   */
  boolean addRefunded(UUID paymentId, long amountKrw) {
    return jdbc.sql(
                """
            UPDATE payment SET refunded_krw = refunded_krw + :a
             WHERE id = :id AND status = 'APPROVED' AND refunded_krw + :a <= amount_krw
            """)
            .param("a", amountKrw)
            .param("id", paymentId)
            .update()
        == 1;
  }

  private int update(String sql, UUID id) {
    return jdbc.sql(sql).param("id", id).update();
  }

  private static Intent toIntent(java.sql.ResultSet rs) throws java.sql.SQLException {
    return new Intent(
        rs.getObject("id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getLong("buyer_id"),
        rs.getLong("amount_krw"),
        rs.getString("state"),
        rs.getTimestamp("expires_at").toInstant());
  }

  private static Payment toPayment(java.sql.ResultSet rs) throws java.sql.SQLException {
    Timestamp approved = rs.getTimestamp("approved_at");
    return new Payment(
        rs.getObject("id", UUID.class),
        rs.getObject("intent_id", UUID.class),
        rs.getString("toss_payment_key"),
        rs.getLong("amount_krw"),
        rs.getString("status"),
        rs.getString("method"),
        approved == null ? null : approved.toInstant());
  }
}
