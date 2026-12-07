package com.kovil.taxinvoice.internal;

import com.kovil.shared.crypto.FieldCipher;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for tax_invoice and cash_receipt rows. Money and time use the DB-side defaults. */
@Repository
class TaxInvoiceRepository {

  /** Buyer-side facts of a paid order: total and the Toss payment method label. */
  record PaidOrder(long totalKrw, String method) {}

  private static final String INVOICE_COLUMNS =
      "id, kind, source_key, party_user_id, counterparty_brn, counterparty_name,"
          + " counterparty_ceo, counterparty_email, supply_krw, vat_krw, issue_date, status,"
          + " attempts, next_attempt_at, provider_ref, last_error";
  private static final String CASH_COLUMNS =
      "id, order_id, buyer_id, amount_krw, purpose, identity_masked, identity_no, status,"
          + " attempts, next_attempt_at, provider_ref, receipt_url, last_error";

  private final JdbcClient jdbc;
  private final FieldCipher cipher;

  TaxInvoiceRepository(JdbcClient jdbc, FieldCipher cipher) {
    this.jdbc = jdbc;
    this.cipher = cipher;
  }

  /**
   * Cash receipt identity numbers (phone or card) are encrypted at rest; masked copy is separate.
   */
  private byte[] seal(String identity) {
    return identity == null ? null : cipher.encrypt(identity);
  }

  private String open(byte[] envelope) {
    return envelope == null ? null : cipher.decrypt(envelope);
  }

  Optional<Long> buyerId(UUID publicId) {
    return jdbc.sql("SELECT id FROM users WHERE public_id = :pid")
        .param("pid", publicId)
        .query(Long.class)
        .optional();
  }

  Optional<PaidOrder> paidOrder(UUID orderId, long buyerId) {
    return jdbc.sql(
            "SELECT o.total_krw, p.method FROM orders o"
                + " JOIN payment_intent pi ON pi.order_id = o.id"
                + " JOIN payment p ON p.intent_id = pi.id"
                + " WHERE o.id = :orderId AND o.buyer_id = :buyerId AND p.status = 'APPROVED'")
        .param("orderId", orderId)
        .param("buyerId", buyerId)
        .query((rs, n) -> new PaidOrder(rs.getLong("total_krw"), rs.getString("method")))
        .optional();
  }

  boolean insertInvoice(InvoiceRow r) {
    return jdbc.sql(
                "INSERT INTO tax_invoice (id, kind, source_key, party_user_id, counterparty_brn,"
                    + " counterparty_name, counterparty_ceo, counterparty_email, supply_krw, vat_krw,"
                    + " total_krw, issue_date) VALUES (:id, :kind, :sourceKey, :party, :brn, :name,"
                    + " :ceo, :email, :supply, :vat, :total, :issueDate)"
                    + " ON CONFLICT (kind, source_key) DO NOTHING")
            .param("id", r.id())
            .param("kind", r.kind())
            .param("sourceKey", r.sourceKey())
            .param("party", r.partyUserId())
            .param("brn", r.counterpartyBrn())
            .param("name", r.counterpartyName())
            .param("ceo", r.counterpartyCeo(), Types.VARCHAR)
            .param("email", r.counterpartyEmail(), Types.VARCHAR)
            .param("supply", r.supplyKrw())
            .param("vat", r.vatKrw())
            .param("total", r.totalKrw())
            .param("issueDate", r.issueDate())
            .update()
        == 1;
  }

  boolean insertCashReceipt(CashReceiptRow r) {
    return jdbc.sql(
                "INSERT INTO cash_receipt (id, order_id, buyer_id, amount_krw, purpose,"
                    + " identity_masked, identity_no) VALUES (:id, :orderId, :buyerId, :amount,"
                    + " :purpose, :masked, :identity) ON CONFLICT (order_id) DO NOTHING")
            .param("id", r.id())
            .param("orderId", r.orderId())
            .param("buyerId", r.buyerId())
            .param("amount", r.amountKrw())
            .param("purpose", r.purpose())
            .param("masked", r.identityMasked())
            .param("identity", seal(r.identityNo()), Types.VARBINARY)
            .update()
        == 1;
  }

  Optional<InvoiceRow> invoice(UUID id) {
    return jdbc.sql("SELECT " + INVOICE_COLUMNS + " FROM tax_invoice WHERE id = :id")
        .param("id", id)
        .query(this::invoiceRow)
        .optional();
  }

  Optional<CashReceiptRow> cashReceipt(UUID id) {
    return jdbc.sql("SELECT " + CASH_COLUMNS + " FROM cash_receipt WHERE id = :id")
        .param("id", id)
        .query(this::cashRow)
        .optional();
  }

  List<InvoiceRow> invoices(String status, int limit) {
    return jdbc.sql(
            "SELECT "
                + INVOICE_COLUMNS
                + " FROM tax_invoice"
                + " WHERE (:status IS NULL OR status = :status)"
                + " ORDER BY created_at DESC LIMIT :limit")
        .param("status", status, Types.VARCHAR)
        .param("limit", limit)
        .query(this::invoiceRow)
        .list();
  }

  List<CashReceiptRow> cashReceipts(String status, int limit) {
    return jdbc.sql(
            "SELECT "
                + CASH_COLUMNS
                + " FROM cash_receipt"
                + " WHERE (:status IS NULL OR status = :status)"
                + " ORDER BY created_at DESC LIMIT :limit")
        .param("status", status, Types.VARCHAR)
        .param("limit", limit)
        .query(this::cashRow)
        .list();
  }

  List<UUID> dueInvoiceIds(Instant now, int limit) {
    return dueIds("tax_invoice", now, limit);
  }

  List<UUID> dueCashReceiptIds(Instant now, int limit) {
    return dueIds("cash_receipt", now, limit);
  }

  private List<UUID> dueIds(String table, Instant now, int limit) {
    return jdbc.sql(
            "SELECT id FROM "
                + table
                + " WHERE status = 'PENDING' AND next_attempt_at <= :now"
                + " ORDER BY next_attempt_at LIMIT :limit")
        .param("now", Timestamp.from(now))
        .param("limit", limit)
        .query(UUID.class)
        .list();
  }

  void saveInvoice(InvoiceRow r) {
    jdbc.sql(
            "UPDATE tax_invoice SET status = :status, attempts = :attempts,"
                + " next_attempt_at = :next, provider_ref = :ref, last_error = :err,"
                + " updated_at = now() WHERE id = :id")
        .param("id", r.id())
        .param("status", r.status())
        .param("attempts", r.attempts())
        .param("next", Timestamp.from(r.nextAttemptAt()))
        .param("ref", r.providerRef(), Types.VARCHAR)
        .param("err", r.lastError(), Types.VARCHAR)
        .update();
  }

  void saveCashReceipt(CashReceiptRow r) {
    jdbc.sql(
            "UPDATE cash_receipt SET status = :status, attempts = :attempts,"
                + " next_attempt_at = :next, provider_ref = :ref, receipt_url = :url,"
                + " last_error = :err, identity_no = :identity, updated_at = now()"
                + " WHERE id = :id")
        .param("id", r.id())
        .param("status", r.status())
        .param("attempts", r.attempts())
        .param("next", Timestamp.from(r.nextAttemptAt()))
        .param("ref", r.providerRef(), Types.VARCHAR)
        .param("url", r.receiptUrl(), Types.VARCHAR)
        .param("err", r.lastError(), Types.VARCHAR)
        .param("identity", seal(r.identityNo()), Types.VARBINARY)
        .update();
  }

  /** Re-queues a FAILED row. Returns 0 when the row is not FAILED. */
  int requeueInvoice(UUID id) {
    return jdbc.sql(
            "UPDATE tax_invoice SET status = 'PENDING', attempts = 0, next_attempt_at = now(),"
                + " last_error = NULL, updated_at = now() WHERE id = :id AND status = 'FAILED'")
        .param("id", id)
        .update();
  }

  int requeueCashReceipt(UUID id) {
    return jdbc.sql(
            "UPDATE cash_receipt SET status = 'PENDING', attempts = 0, next_attempt_at = now(),"
                + " last_error = NULL, updated_at = now() WHERE id = :id AND status = 'FAILED'")
        .param("id", id)
        .update();
  }

  /** Locks a due PENDING invoice; SKIP LOCKED lets parallel job nodes take different rows. */
  Optional<InvoiceRow> lockDueInvoice(UUID id, Instant now) {
    return jdbc.sql(
            "SELECT "
                + INVOICE_COLUMNS
                + " FROM tax_invoice WHERE id = :id AND status = 'PENDING'"
                + " AND next_attempt_at <= :now FOR UPDATE SKIP LOCKED")
        .param("id", id)
        .param("now", Timestamp.from(now))
        .query(this::invoiceRow)
        .optional();
  }

  Optional<CashReceiptRow> lockDueCashReceipt(UUID id, Instant now) {
    return jdbc.sql(
            "SELECT "
                + CASH_COLUMNS
                + " FROM cash_receipt WHERE id = :id AND status = 'PENDING'"
                + " AND next_attempt_at <= :now FOR UPDATE SKIP LOCKED")
        .param("id", id)
        .param("now", Timestamp.from(now))
        .query(this::cashRow)
        .optional();
  }

  private InvoiceRow invoiceRow(ResultSet rs, int n) throws SQLException {
    return new InvoiceRow(
        rs.getObject("id", UUID.class),
        rs.getString("kind"),
        rs.getString("source_key"),
        rs.getLong("party_user_id"),
        rs.getString("counterparty_brn"),
        rs.getString("counterparty_name"),
        rs.getString("counterparty_ceo"),
        rs.getString("counterparty_email"),
        rs.getLong("supply_krw"),
        rs.getLong("vat_krw"),
        rs.getObject("issue_date", LocalDate.class),
        rs.getString("status"),
        rs.getInt("attempts"),
        rs.getTimestamp("next_attempt_at").toInstant(),
        rs.getString("provider_ref"),
        rs.getString("last_error"));
  }

  private CashReceiptRow cashRow(ResultSet rs, int n) throws SQLException {
    return new CashReceiptRow(
        rs.getObject("id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getLong("buyer_id"),
        rs.getLong("amount_krw"),
        rs.getString("purpose"),
        rs.getString("identity_masked"),
        open(rs.getBytes("identity_no")),
        rs.getString("status"),
        rs.getInt("attempts"),
        rs.getTimestamp("next_attempt_at").toInstant(),
        rs.getString("provider_ref"),
        rs.getString("receipt_url"),
        rs.getString("last_error"));
  }
}
