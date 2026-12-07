package com.kovil.taxinvoice.internal;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Principals;
import com.kovil.shared.web.ApiException;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.B2bRequest;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.CashReceiptRequest;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.CashReceiptView;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.InvoiceView;
import com.kovil.taxinvoice.internal.TaxInvoiceRepository.PaidOrder;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Buyer requests (B2B invoice, cash receipt) and staff list and retry for both. */
@Service
public class TaxInvoiceService {

  static final String KIND_B2B = "B2B_BUYER";
  static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  private static final int LIMIT = 100;
  private static final int MAX_NAME = 200;
  private static final int MAX_CEO = 100;
  private static final int MAX_EMAIL = 254;
  private static final String VIRTUAL_ACCOUNT = "VBANK";
  private static final Set<String> STATUSES = Set.of("PENDING", "ISSUED", "FAILED");

  private final TaxInvoiceRepository repo;
  private final Clock clock;

  public TaxInvoiceService(TaxInvoiceRepository repo, Clock clock) {
    this.repo = repo;
    this.clock = clock;
  }

  @Transactional
  public InvoiceView requestB2b(Jwt jwt, B2bRequest req) {
    long buyerId = buyerId(jwt);
    String brn = Identifiers.brn(req.brn());
    if (brn == null) {
      throw invalid("brn must be a 10-digit 사업자등록번호");
    }
    String name = bounded(req.companyName(), MAX_NAME, "companyName is required");
    String ceo = optional(req.ceoName(), MAX_CEO, "ceoName is too long");
    String email = optional(req.email(), MAX_EMAIL, "email is too long");
    PaidOrder order = paidOrder(req.orderId(), buyerId);
    long vat = TaxMath.vat(order.totalKrw());
    InvoiceRow row =
        new InvoiceRow(
            UUID.randomUUID(),
            KIND_B2B,
            req.orderId().toString(),
            buyerId,
            brn,
            name,
            ceo,
            email,
            order.totalKrw() - vat,
            vat,
            LocalDate.now(clock.withZone(SEOUL)),
            "PENDING",
            0,
            Instant.now(clock),
            null,
            null);
    if (!repo.insertInvoice(row)) {
      throw ProblemException.conflict(
          ProblemException.ILLEGAL_TRANSITION, "tax invoice already requested for this order");
    }
    return toView(row);
  }

  @Transactional
  public CashReceiptView requestCashReceipt(Jwt jwt, CashReceiptRequest req) {
    long buyerId = buyerId(jwt);
    PaidOrder order = paidOrder(req.orderId(), buyerId);
    if (!VIRTUAL_ACCOUNT.equals(order.method())) {
      throw invalid("cash receipt is issued for virtual-account payments only");
    }
    String purpose = req.purpose();
    String identity = req.identityNo() == null ? "" : req.identityNo().replaceAll("[\\s-]", "");
    if (!Identifiers.INCOME_DEDUCTION.equals(purpose)
        && !Identifiers.EXPENSE_PROOF.equals(purpose)) {
      throw invalid("purpose must be INCOME_DEDUCTION or EXPENSE_PROOF");
    }
    if (!Identifiers.validIdentity(purpose, identity)) {
      throw invalid("identityNo does not match the purpose");
    }
    CashReceiptRow row =
        new CashReceiptRow(
            UUID.randomUUID(),
            req.orderId(),
            buyerId,
            order.totalKrw(),
            purpose,
            Identifiers.mask(identity),
            identity,
            "PENDING",
            0,
            Instant.now(clock),
            null,
            null,
            null);
    if (!repo.insertCashReceipt(row)) {
      throw ProblemException.conflict(
          ProblemException.ILLEGAL_TRANSITION, "cash receipt already requested for this order");
    }
    return toView(row);
  }

  @Transactional(readOnly = true)
  public List<InvoiceView> listInvoices(String status) {
    checkStatus(status);
    return repo.invoices(status, LIMIT).stream().map(TaxInvoiceService::toView).toList();
  }

  @Transactional(readOnly = true)
  public List<CashReceiptView> listCashReceipts(String status) {
    checkStatus(status);
    return repo.cashReceipts(status, LIMIT).stream().map(TaxInvoiceService::toView).toList();
  }

  @Transactional
  public InvoiceView retryInvoice(UUID id) {
    if (repo.requeueInvoice(id) == 0) {
      throw ProblemException.conflict(
          ProblemException.ILLEGAL_TRANSITION, "only FAILED invoices retry");
    }
    return repo.invoice(id)
        .map(TaxInvoiceService::toView)
        .orElseThrow(() -> ProblemException.notFound("tax invoice not found"));
  }

  @Transactional
  public CashReceiptView retryCashReceipt(UUID id) {
    if (repo.requeueCashReceipt(id) == 0) {
      throw ProblemException.conflict(
          ProblemException.ILLEGAL_TRANSITION, "only FAILED receipts retry");
    }
    return repo.cashReceipt(id)
        .map(TaxInvoiceService::toView)
        .orElseThrow(() -> ProblemException.notFound("cash receipt not found"));
  }

  private long buyerId(Jwt jwt) {
    return repo.buyerId(Principals.publicId(jwt))
        .orElseThrow(() -> ProblemException.forbidden("unknown buyer"));
  }

  private PaidOrder paidOrder(UUID orderId, long buyerId) {
    return repo.paidOrder(orderId, buyerId)
        .orElseThrow(() -> ProblemException.notFound("paid order not found"));
  }

  private static void checkStatus(String status) {
    if (status != null && !STATUSES.contains(status)) {
      throw invalid("unknown status");
    }
  }

  private static String bounded(String raw, int max, String message) {
    String value = raw == null ? "" : raw.trim();
    if (value.isEmpty() || value.length() > max) {
      throw invalid(message);
    }
    return value;
  }

  private static String optional(String raw, int max, String message) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    return bounded(raw, max, message);
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", detail);
  }

  static InvoiceView toView(InvoiceRow r) {
    return new InvoiceView(
        r.id(),
        r.kind(),
        r.sourceKey(),
        r.status(),
        r.supplyKrw(),
        r.vatKrw(),
        r.attempts(),
        r.providerRef(),
        r.lastError());
  }

  static CashReceiptView toView(CashReceiptRow r) {
    return new CashReceiptView(
        r.id(),
        r.orderId(),
        r.status(),
        r.amountKrw(),
        r.purpose(),
        r.identityMasked(),
        r.attempts(),
        r.receiptUrl(),
        r.lastError());
  }
}
