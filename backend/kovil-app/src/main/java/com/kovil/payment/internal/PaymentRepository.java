package com.kovil.payment.internal;

import com.kovil.payment.api.CancellationCertificate;
import com.kovil.payment.api.PaymentReceipt;
import com.kovil.payment.api.VirtualAccount;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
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
      "id, intent_id, toss_payment_key, amount_krw, status, method, approved_at, easy_pay_provider";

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
      Instant approvedAt,
      String easyPayProvider) {

    /** Card payments have no easy-pay provider. */
    Payment(
        UUID id,
        UUID intentId,
        String tossPaymentKey,
        long amountKrw,
        String status,
        String method,
        Instant approvedAt) {
      this(id, intentId, tossPaymentKey, amountKrw, status, method, approvedAt, null);
    }
  }

  Optional<Intent> findIntentByOrder(UUID orderId) {
    return jdbc.sql("SELECT " + INTENT_COLUMNS + " FROM payment_intent WHERE order_id = :o")
        .param("o", orderId)
        .query((rs, n) -> toIntent(rs))
        .optional();
  }

  /** Only a live CREATED intent moves; a later expiry never shortens it. */
  void extendIntent(UUID orderId, Instant until) {
    jdbc.sql(
            """
            UPDATE payment_intent SET expires_at = :until, updated_at = now()
            WHERE order_id = :o AND state = 'CREATED' AND expires_at < :until
            """)
        .param("o", orderId)
        .param("until", Timestamp.from(until))
        .update();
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

  /** Stores the issued account and parks the intent until the deposit (or expiry) arrives. */
  boolean markIntentWaitingForDeposit(UUID id, String paymentKey, VirtualAccount va) {
    return jdbc.sql(
                """
            UPDATE payment_intent SET state = 'WAITING_FOR_DEPOSIT', toss_payment_key = :k,
                   va_bank_code = :b, va_account_number = :n, va_due_at = :d,
                   va_issued_at = now(), updated_at = now()
             WHERE id = :id AND state IN ('CREATED', 'CONFIRMING')
            """)
            .param("k", paymentKey)
            .param("b", va.bankCode())
            .param("n", va.accountNumber())
            .param("d", Timestamp.from(va.dueAt()))
            .param("id", id)
            .update()
        == 1;
  }

  /** Issued account of an intent; empty when the intent never reached VBANK. */
  Optional<VirtualAccount> findVirtualAccount(UUID intentId) {
    return jdbc.sql(
            """
            SELECT va_bank_code, va_account_number, va_due_at FROM payment_intent
             WHERE id = :id AND va_account_number IS NOT NULL
            """)
        .param("id", intentId)
        .query(
            (rs, n) ->
                new VirtualAccount(
                    rs.getString("va_bank_code"),
                    rs.getString("va_account_number"),
                    rs.getTimestamp("va_due_at").toInstant()))
        .optional();
  }

  /** Waiting virtual accounts issued at or before cutoff and not yet reminded, up to limit. */
  List<Intent> findVirtualAccountsDueReminder(Instant cutoff, int limit) {
    return jdbc.sql(
            "SELECT "
                + INTENT_COLUMNS
                + " FROM payment_intent WHERE state = 'WAITING_FOR_DEPOSIT'"
                + " AND va_reminded_at IS NULL AND va_issued_at <= :cutoff"
                + " ORDER BY va_issued_at LIMIT :limit")
        .param("cutoff", Timestamp.from(cutoff))
        .param("limit", limit)
        .query((rs, n) -> toIntent(rs))
        .list();
  }

  void markVirtualAccountReminded(UUID intentId) {
    jdbc.sql("UPDATE payment_intent SET va_reminded_at = now() WHERE id = :id")
        .param("id", intentId)
        .update();
  }

  /** Waiting virtual-account intents, oldest first, for the deposit reconcile sweep. */
  List<Intent> findWaitingVirtualAccounts(int limit) {
    return jdbc.sql(
            "SELECT "
                + INTENT_COLUMNS
                + " FROM payment_intent WHERE state = 'WAITING_FOR_DEPOSIT'"
                + " ORDER BY updated_at LIMIT :limit")
        .param("limit", limit)
        .query((rs, n) -> toIntent(rs))
        .list();
  }

  /** Waiting intents whose deposit window has passed, oldest first, up to limit. */
  List<Intent> findExpiredVirtualAccounts(int limit) {
    return jdbc.sql(
            "SELECT "
                + INTENT_COLUMNS
                + " FROM payment_intent WHERE state = 'WAITING_FOR_DEPOSIT'"
                + " AND va_due_at <= now() ORDER BY va_due_at LIMIT :limit")
        .param("limit", limit)
        .query((rs, n) -> toIntent(rs))
        .list();
  }

  boolean markIntentConfirmed(UUID id, String paymentKey) {
    return jdbc.sql(
                """
            UPDATE payment_intent SET state = 'CONFIRMED', toss_payment_key = :k, updated_at = now()
             WHERE id = :id AND state IN ('CREATED', 'CONFIRMING', 'WAITING_FOR_DEPOSIT')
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
             WHERE id = :id AND state IN ('CREATED', 'CONFIRMING', 'WAITING_FOR_DEPOSIT')
            """)
            .param("c", code)
            .param("id", id)
            .update()
        == 1;
  }

  /**
   * Expires up to limit CREATED or CONFIRMING intents past their deadline. A CONFIRMING row whose
   * Toss call died would otherwise block every retry (409) until the order hold lapsed.
   */
  int expireStaleIntents(int limit) {
    return jdbc.sql(
            "UPDATE payment_intent SET state = 'EXPIRED', updated_at = now()"
                + " WHERE id IN (SELECT id FROM payment_intent"
                + " WHERE state IN ('CREATED', 'CONFIRMING') AND expires_at <= now()"
                + " ORDER BY expires_at LIMIT :limit)")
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
            INSERT INTO payment (id, intent_id, toss_payment_key, amount_krw, status, method,
                                 approved_at, easy_pay_provider)
            VALUES (:id, :i, :k, :a, 'APPROVED', :m, :t, :e)
            ON CONFLICT DO NOTHING
            """)
            .param("id", p.id())
            .param("i", p.intentId())
            .param("k", p.tossPaymentKey())
            .param("a", p.amountKrw())
            .param("m", p.method())
            .param("t", p.approvedAt() == null ? null : Timestamp.from(p.approvedAt()))
            .param("e", p.easyPayProvider())
            .update()
        == 1;
  }

  /** Stores Toss receipt links on the payment row; a null link keeps the stored value. */
  void attachReceipts(UUID paymentId, String cardReceiptUrl, String cashReceiptUrl) {
    jdbc.sql(
            """
            UPDATE payment
            SET receipt_url = COALESCE(:card, receipt_url),
                cash_receipt_url = COALESCE(:cash, cash_receipt_url)
            WHERE id = :id
            """)
        .param("id", paymentId)
        .param("card", cardReceiptUrl)
        .param("cash", cashReceiptUrl)
        .update();
  }

  /** Stores card brand and last four digits; a null value keeps the stored one. */
  void attachCard(UUID paymentId, String cardBrand, String cardLast4) {
    jdbc.sql(
            """
            UPDATE payment
            SET card_brand = COALESCE(:brand, card_brand),
                card_last4 = COALESCE(:last4, card_last4)
            WHERE id = :id
            """)
        .param("id", paymentId)
        .param("brand", cardBrand)
        .param("last4", cardLast4)
        .update();
  }

  boolean intentOwnedBy(UUID orderId, long buyerId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM payment_intent WHERE order_id = :o AND buyer_id = :b)")
        .param("o", orderId)
        .param("b", buyerId)
        .query(Boolean.class)
        .single();
  }

  /** Receipt links of every payment on one order, oldest first. */
  List<PaymentReceipt> receipts(UUID orderId) {
    return jdbc.sql(
            """
            SELECT p.id, p.method, p.amount_krw, p.approved_at, p.status,
                   p.receipt_url, p.cash_receipt_url, p.card_brand, p.card_last4
            FROM payment p JOIN payment_intent i ON i.id = p.intent_id
            WHERE i.order_id = :o
            ORDER BY p.created_at
            """)
        .param("o", orderId)
        .query(
            (rs, n) ->
                new PaymentReceipt(
                    rs.getObject("id", UUID.class),
                    rs.getString("method"),
                    rs.getLong("amount_krw"),
                    rs.getTimestamp("approved_at") == null
                        ? null
                        : rs.getTimestamp("approved_at").toInstant(),
                    rs.getString("status"),
                    rs.getString("receipt_url"),
                    rs.getString("cash_receipt_url"),
                    rs.getString("card_brand"),
                    rs.getString("card_last4")))
        .list();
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
   * Adds amountKrw to refunded_krw and retainedKrw to retained_krw, only while the total stays
   * within the captured amount. The row lock taken by this UPDATE serializes concurrent refunds on
   * the same payment.
   */
  boolean addRefunded(UUID paymentId, long amountKrw, long retainedKrw) {
    return jdbc.sql(
                """
            UPDATE payment SET refunded_krw = refunded_krw + :a, retained_krw = retained_krw + :r
             WHERE id = :id AND status = 'APPROVED' AND refunded_krw + :a <= amount_krw
            """)
            .param("a", amountKrw)
            .param("r", retainedKrw)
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
        approved == null ? null : approved.toInstant(),
        rs.getString("easy_pay_provider"));
  }

  /** Reserves a refund as PENDING in the caller's transaction. False when this refund id exists. */
  boolean insertPendingRefund(UUID refundId, UUID paymentId, long amountKrw, String reason) {
    return insertPendingRefund(refundId, paymentId, amountKrw, reason, null);
  }

  /** As above, with the sealed refund account of a virtual-account cancel (null otherwise). */
  boolean insertPendingRefund(
      UUID refundId, UUID paymentId, long amountKrw, String reason, byte[] accountEnc) {
    return jdbc.sql(
                """
            INSERT INTO payment_refund (id, payment_id, amount_krw, status, reason, refund_account_enc)
            VALUES (:id, :p, :a, 'PENDING', :r, CAST(:acc AS BYTEA)) ON CONFLICT (id) DO NOTHING
            """)
            .param("id", refundId)
            .param("p", paymentId)
            .param("a", amountKrw)
            .param("r", reason)
            .param("acc", accountEnc)
            .update()
        == 1;
  }

  /** True when a captured virtual-account payment of the order still has money to refund. */
  boolean openVirtualAccountPayment(UUID orderId) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM payment p JOIN payment_intent i ON i.id = p.intent_id
             WHERE i.order_id = :o AND p.method = 'VBANK' AND p.status = 'APPROVED'
               AND p.refunded_krw < p.amount_krw)
            """)
        .param("o", orderId)
        .query(Boolean.class)
        .single();
  }

  /** A refund reserved by the caller, with what the PG call needs. */
  record PendingRefund(
      UUID id,
      UUID paymentId,
      long buyerId,
      long amountKrw,
      String reason,
      String status,
      String tossPaymentKey,
      byte[] accountEnc) {}

  Optional<PendingRefund> findRefund(UUID refundId) {
    return jdbc.sql(
            """
            SELECT r.id, r.payment_id, i.buyer_id, r.amount_krw, r.reason, r.status,
                   p.toss_payment_key, r.refund_account_enc
              FROM payment_refund r
              JOIN payment p ON p.id = r.payment_id
              JOIN payment_intent i ON i.id = p.intent_id
             WHERE r.id = :id
            """)
        .param("id", refundId)
        .query(
            (rs, n) ->
                new PendingRefund(
                    rs.getObject("id", UUID.class),
                    rs.getObject("payment_id", UUID.class),
                    rs.getLong("buyer_id"),
                    rs.getLong("amount_krw"),
                    rs.getString("reason"),
                    rs.getString("status"),
                    rs.getString("toss_payment_key"),
                    rs.getBytes("refund_account_enc")))
        .optional();
  }

  boolean markRefundDone(UUID refundId, String cancelApprovalNo) {
    return jdbc.sql(
                "UPDATE payment_refund SET status = 'DONE', settled_at = now(), lease_until = NULL,"
                    + " cancel_approval_no = COALESCE(:approval, cancel_approval_no)"
                    + " WHERE id = :id AND status = 'PENDING'")
            .param("id", refundId)
            .param("approval", cancelApprovalNo)
            .update()
        == 1;
  }

  /** Latest completed refund of the order, or empty while nothing has been refunded. */
  Optional<CancellationCertificate> cancellationCertificate(UUID orderId) {
    return jdbc.sql(
            "SELECT i.order_id, r.amount_krw, r.settled_at, r.cancel_approval_no"
                + " FROM payment_refund r"
                + " JOIN payment p ON p.id = r.payment_id"
                + " JOIN payment_intent i ON i.id = p.intent_id"
                + " WHERE i.order_id = :o AND r.status = 'DONE'"
                + " ORDER BY r.settled_at DESC LIMIT 1")
        .param("o", orderId)
        .query(
            (rs, n) ->
                new CancellationCertificate(
                    rs.getObject("order_id", UUID.class),
                    rs.getLong("amount_krw"),
                    rs.getTimestamp("settled_at").toInstant(),
                    rs.getString("cancel_approval_no")))
        .optional();
  }

  /**
   * Gives the reserved amount back after a definite rejection. Runs in the caller's transaction.
   */
  boolean failRefund(UUID refundId, UUID paymentId, long amountKrw) {
    boolean flipped =
        jdbc.sql(
                    "UPDATE payment_refund SET status = 'FAILED', settled_at = now()"
                        + " WHERE id = :id AND status = 'PENDING'")
                .param("id", refundId)
                .update()
            == 1;
    if (flipped) {
      jdbc.sql("UPDATE payment SET refunded_krw = refunded_krw - :a WHERE id = :p")
          .param("a", amountKrw)
          .param("p", paymentId)
          .update();
    }
    return flipped;
  }

  void markFullyCanceled(UUID paymentId) {
    jdbc.sql(
            "UPDATE payment SET status = 'CANCELED', canceled_at = now()"
                + " WHERE id = :id AND status = 'APPROVED' AND refunded_krw = amount_krw")
        .param("id", paymentId)
        .update();
  }

  /** Claims PENDING refunds older than the cutoff whose lease has lapsed, for the reconciler. */
  List<UUID> claimStaleRefunds(Instant now, Instant cutoff, Instant leaseUntil, int limit) {
    return jdbc.sql(
            """
            UPDATE payment_refund SET lease_until = :lease
             WHERE id IN (SELECT id FROM payment_refund
                           WHERE status = 'PENDING' AND created_at < :cutoff
                             AND (lease_until IS NULL OR lease_until < :now)
                           ORDER BY created_at LIMIT :lim FOR UPDATE SKIP LOCKED)
            RETURNING id
            """)
        .param("lease", Timestamp.from(leaseUntil))
        .param("now", Timestamp.from(now))
        .param("cutoff", Timestamp.from(cutoff))
        .param("lim", limit)
        .query(UUID.class)
        .list();
  }
}
