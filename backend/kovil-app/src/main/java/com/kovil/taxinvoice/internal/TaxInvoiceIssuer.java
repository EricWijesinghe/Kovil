package com.kovil.taxinvoice.internal;

import com.kovil.taxinvoice.api.CashReceiptProvider;
import com.kovil.taxinvoice.api.TaxInvoiceProvider;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Issues one due row per transaction. With no provider bean or no supplier BRN the row stays
 * PENDING untouched, so enabling a provider later drains the backlog without manual steps.
 */
@Component
public class TaxInvoiceIssuer {

  private final TaxInvoiceRepository repo;
  private final ObjectProvider<TaxInvoiceProvider> invoiceProvider;
  private final ObjectProvider<CashReceiptProvider> receiptProvider;
  private final TaxInvoiceProperties properties;
  private final Clock clock;

  TaxInvoiceIssuer(
      TaxInvoiceRepository repo,
      ObjectProvider<TaxInvoiceProvider> invoiceProvider,
      ObjectProvider<CashReceiptProvider> receiptProvider,
      TaxInvoiceProperties properties,
      Clock clock) {
    this.repo = repo;
    this.invoiceProvider = invoiceProvider;
    this.receiptProvider = receiptProvider;
    this.properties = properties;
    this.clock = clock;
  }

  @Transactional
  public void issueInvoice(UUID id) {
    TaxInvoiceProvider provider = invoiceProvider.getIfAvailable();
    if (provider == null || properties.supplierBrn().isBlank()) {
      return;
    }
    Instant now = clock.instant();
    repo.lockDueInvoice(id, now).ifPresent(row -> applyInvoice(provider, row, now));
  }

  private void applyInvoice(TaxInvoiceProvider provider, InvoiceRow row, Instant now) {
    try {
      var result = provider.issue(command(row));
      repo.saveInvoice(withState(row, "ISSUED", row.attempts(), now, result.providerRef(), null));
    } catch (RuntimeException e) {
      repo.saveInvoice(failed(row, now, e));
    }
  }

  private InvoiceRow withState(
      InvoiceRow r, String status, int attempts, Instant next, String ref, String err) {
    return new InvoiceRow(
        r.id(),
        r.kind(),
        r.sourceKey(),
        r.partyUserId(),
        r.counterpartyBrn(),
        r.counterpartyName(),
        r.counterpartyCeo(),
        r.counterpartyEmail(),
        r.supplyKrw(),
        r.vatKrw(),
        r.issueDate(),
        status,
        attempts,
        next,
        ref,
        err);
  }

  private InvoiceRow failed(InvoiceRow row, Instant now, RuntimeException e) {
    int attempts = row.attempts() + 1;
    String status = IssueRetryPolicy.exhausted(attempts) ? "FAILED" : "PENDING";
    Instant next = IssueRetryPolicy.nextAttempt(now, attempts);
    return withState(row, status, attempts, next, null, IssueRetryPolicy.describe(e));
  }

  private TaxInvoiceProvider.Command command(InvoiceRow r) {
    return new TaxInvoiceProvider.Command(
        r.id().toString(),
        r.issueDate(),
        properties.supplierBrn(),
        properties.supplierName(),
        properties.supplierCeo(),
        r.counterpartyBrn(),
        r.counterpartyName(),
        r.counterpartyCeo(),
        r.counterpartyEmail(),
        r.supplyKrw(),
        r.vatKrw());
  }

  @Transactional
  public void issueCashReceipt(UUID id) {
    CashReceiptProvider provider = receiptProvider.getIfAvailable();
    if (provider == null) {
      return;
    }
    Instant now = clock.instant();
    repo.lockDueCashReceipt(id, now).ifPresent(row -> applyReceipt(provider, row, now));
  }

  private void applyReceipt(CashReceiptProvider provider, CashReceiptRow row, Instant now) {
    try {
      var command =
          new CashReceiptProvider.Command(
              row.id().toString(),
              "KOVIL order " + row.orderId(),
              row.amountKrw(),
              row.purpose(),
              row.identityNo());
      var result = provider.issue(command);
      repo.saveCashReceipt(
          receiptState(
              row, "ISSUED", row.attempts(), now, result.receiptKey(), result.receiptUrl(), null));
    } catch (RuntimeException e) {
      int attempts = row.attempts() + 1;
      String status = IssueRetryPolicy.exhausted(attempts) ? "FAILED" : "PENDING";
      Instant next = IssueRetryPolicy.nextAttempt(now, attempts);
      repo.saveCashReceipt(
          receiptState(row, status, attempts, next, null, null, IssueRetryPolicy.describe(e)));
    }
  }

  private CashReceiptRow receiptState(
      CashReceiptRow r,
      String status,
      int attempts,
      Instant next,
      String ref,
      String url,
      String err) {
    String identity = "ISSUED".equals(status) ? null : r.identityNo();
    return new CashReceiptRow(
        r.id(),
        r.orderId(),
        r.buyerId(),
        r.amountKrw(),
        r.purpose(),
        r.identityMasked(),
        identity,
        status,
        attempts,
        next,
        ref,
        url,
        err);
  }
}
