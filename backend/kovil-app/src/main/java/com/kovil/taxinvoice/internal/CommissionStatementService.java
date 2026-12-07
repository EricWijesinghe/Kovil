package com.kovil.taxinvoice.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.StatementResult;
import com.kovil.taxinvoice.internal.StatementRepository.SellerTotals;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monthly seller commission statements. Each statement queues a SELLER_COMMISSION tax invoice from
 * the platform to the seller (agency model, ADR-033). Re-running a month is a no-op.
 */
@Service
public class CommissionStatementService {

  private final StatementRepository statements;
  private final TaxInvoiceRepository invoices;

  public CommissionStatementService(StatementRepository statements, TaxInvoiceRepository invoices) {
    this.statements = statements;
    this.invoices = invoices;
  }

  @Transactional
  public StatementResult generate(String month) {
    YearMonth period = parse(month);
    Instant from = period.atDay(1).atStartOfDay(TaxInvoiceService.SEOUL).toInstant();
    Instant to = period.plusMonths(1).atDay(1).atStartOfDay(TaxInvoiceService.SEOUL).toInstant();
    int created = 0;
    int skipped = 0;
    for (SellerTotals totals : statements.sellerTotals(from, to)) {
      if (issue(totals, period)) {
        created++;
      } else {
        skipped++;
      }
    }
    return new StatementResult(created, skipped);
  }

  private boolean issue(SellerTotals t, YearMonth period) {
    String brn = Identifiers.brn(t.bizRegNo());
    if (brn == null || t.commission() <= 0) {
      return false;
    }
    UUID statementId = UUID.randomUUID();
    LocalDate firstDay = period.atDay(1);
    if (!statements.insertStatement(
        statementId, t.sellerId(), firstDay, t.orders(), t.gross(), t.commission())) {
      return false;
    }
    long vat = TaxMath.vat(t.commission());
    invoices.insertInvoice(
        new InvoiceRow(
            UUID.randomUUID(),
            "SELLER_COMMISSION",
            statementId.toString(),
            t.sellerId(),
            brn,
            t.shopName(),
            null,
            null,
            t.commission() - vat,
            vat,
            period.atEndOfMonth(),
            "PENDING",
            0,
            Instant.now(),
            null,
            null));
    return true;
  }

  private static YearMonth parse(String month) {
    try {
      return YearMonth.parse(month);
    } catch (RuntimeException e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "month must be YYYY-MM");
    }
  }
}
