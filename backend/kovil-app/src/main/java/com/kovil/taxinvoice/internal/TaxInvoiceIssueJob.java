package com.kovil.taxinvoice.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Drains due PENDING tax invoices and cash receipts in small batches. */
@Component
class TaxInvoiceIssueJob {

  private static final int BATCH = 20;

  private final TaxInvoiceRepository repo;
  private final TaxInvoiceIssuer issuer;
  private final Clock clock;

  TaxInvoiceIssueJob(TaxInvoiceRepository repo, TaxInvoiceIssuer issuer, Clock clock) {
    this.repo = repo;
    this.issuer = issuer;
    this.clock = clock;
  }

  @HeartbeatJob("taxinvoice-issue")
  @Scheduled(fixedDelayString = "${kovil.taxinvoice.issue-interval:PT1M}")
  void run() {
    Instant now = clock.instant();
    repo.dueInvoiceIds(now, BATCH).forEach(issuer::issueInvoice);
    repo.dueCashReceiptIds(now, BATCH).forEach(issuer::issueCashReceipt);
  }
}
