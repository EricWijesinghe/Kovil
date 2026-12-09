package com.kovil.payment.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only SQL for the finance refund lookup. Every query is parameterized. */
@Repository
class PaymentRefundAdminRepository {

  record PaymentRow(
      UUID id,
      UUID orderId,
      long buyerId,
      long amountKrw,
      long refundedKrw,
      String status,
      boolean overseasCard,
      Instant canceledAt) {}

  record RefundRow(UUID id, long amountKrw, Instant createdAt, String cancelApprovalNo) {}

  private static final String PAYMENT_SELECT =
      "SELECT p.id, i.order_id, i.buyer_id, p.amount_krw, p.refunded_krw, p.status,"
          + " COALESCE(p.is_domestic_card, TRUE) = FALSE AS overseas, p.canceled_at"
          + " FROM payment p JOIN payment_intent i ON i.id = p.intent_id";

  private final JdbcClient jdbc;

  PaymentRefundAdminRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<PaymentRow> paymentsOfOrder(UUID orderId, boolean overseasOnly) {
    return jdbc.sql(
            PAYMENT_SELECT
                + " WHERE i.order_id = :o"
                + " AND (NOT :ov OR COALESCE(p.is_domestic_card, TRUE) = FALSE)"
                + " ORDER BY p.created_at")
        .param("o", orderId)
        .param("ov", overseasOnly)
        .query(PaymentRefundAdminRepository::mapPayment)
        .list();
  }

  Optional<PaymentRow> findPayment(UUID paymentId) {
    return jdbc.sql(PAYMENT_SELECT + " WHERE p.id = :p")
        .param("p", paymentId)
        .query(PaymentRefundAdminRepository::mapPayment)
        .optional();
  }

  Optional<String> paymentKeyOf(UUID paymentId) {
    return jdbc.sql("SELECT toss_payment_key FROM payment WHERE id = :p")
        .param("p", paymentId)
        .query(String.class)
        .optional();
  }

  List<RefundRow> refundsOf(UUID paymentId) {
    return jdbc.sql(
            "SELECT id, amount_krw, created_at, cancel_approval_no FROM payment_refund"
                + " WHERE payment_id = :p ORDER BY created_at")
        .param("p", paymentId)
        .query(
            (rs, n) ->
                new RefundRow(
                    rs.getObject("id", UUID.class),
                    rs.getLong("amount_krw"),
                    rs.getTimestamp("created_at").toInstant(),
                    rs.getString("cancel_approval_no")))
        .list();
  }

  private static PaymentRow mapPayment(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
    Timestamp canceled = rs.getTimestamp("canceled_at");
    return new PaymentRow(
        rs.getObject("id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getLong("buyer_id"),
        rs.getLong("amount_krw"),
        rs.getLong("refunded_krw"),
        rs.getString("status"),
        rs.getBoolean("overseas"),
        canceled == null ? null : canceled.toInstant());
  }
}
