package com.kovil.payment.internal;

import com.kovil.payment.api.AdminPaymentDtos.PaymentExceptionRow;
import com.kovil.payment.api.AdminPaymentDtos.VirtualAccountRow;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Parameterized SQL for the virtual-account list and the payment exception queue. */
@Repository
class PaymentExceptionRepository {

  /** The exception fields the refund path needs. */
  record ExceptionRef(UUID id, UUID orderId, long amountKrw, String status) {}

  private final JdbcClient jdbc;

  PaymentExceptionRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<VirtualAccountRow> virtualAccounts(String state) {
    return jdbc.sql(
            "SELECT id, order_id, amount_krw, state, va_bank_code, va_account_number, va_due_at,"
                + " created_at FROM payment_intent"
                + " WHERE va_account_number IS NOT NULL AND state = :s ORDER BY va_due_at")
        .param("s", state)
        .query(
            (rs, n) ->
                new VirtualAccountRow(
                    rs.getObject("id", UUID.class),
                    rs.getObject("order_id", UUID.class),
                    rs.getLong("amount_krw"),
                    rs.getString("state"),
                    rs.getString("va_bank_code"),
                    rs.getString("va_account_number"),
                    instant(rs.getTimestamp("va_due_at")),
                    instant(rs.getTimestamp("created_at"))))
        .list();
  }

  List<PaymentExceptionRow> exceptions(String status) {
    return jdbc.sql(
            "SELECT id, kind, order_id, payment_id, amount_krw, status, detail, created_at"
                + " FROM payment_exception WHERE status = :s ORDER BY created_at")
        .param("s", status)
        .query(
            (rs, n) ->
                new PaymentExceptionRow(
                    rs.getObject("id", UUID.class),
                    rs.getString("kind"),
                    rs.getObject("order_id", UUID.class),
                    rs.getObject("payment_id", UUID.class),
                    rs.getLong("amount_krw"),
                    rs.getString("status"),
                    rs.getString("detail"),
                    instant(rs.getTimestamp("created_at"))))
        .list();
  }

  Optional<ExceptionRef> findException(UUID id) {
    return jdbc.sql("SELECT id, order_id, amount_krw, status FROM payment_exception WHERE id = :id")
        .param("id", id)
        .query(
            (rs, n) ->
                new ExceptionRef(
                    rs.getObject("id", UUID.class),
                    rs.getObject("order_id", UUID.class),
                    rs.getLong("amount_krw"),
                    rs.getString("status")))
        .optional();
  }

  /** Marks an OPEN exception refunded. False when it was already resolved (lost a race). */
  boolean markRefunded(UUID id, long actorId, String reason) {
    return jdbc.sql(
                "UPDATE payment_exception SET status = 'REFUNDED', resolved_reason = :r,"
                    + " resolved_by = :u, resolved_at = now()"
                    + " WHERE id = :id AND status = 'OPEN'")
            .param("r", reason)
            .param("u", actorId)
            .param("id", id)
            .update()
        == 1;
  }

  private static Instant instant(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }
}
