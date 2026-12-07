package com.kovil.taxinvoice.api;

import java.time.LocalDate;

/** Port to an electronic tax invoice provider (e.g. Popbill). Implementations are env-gated. */
public interface TaxInvoiceProvider {

  /** Issues one invoice. {@code mgtKey} is the idempotent management key (our row id). */
  IssueResult issue(Command command);

  record Command(
      String mgtKey,
      LocalDate issueDate,
      String supplierBrn,
      String supplierName,
      String supplierCeo,
      String buyerBrn,
      String buyerName,
      String buyerCeo,
      String buyerEmail,
      long supplyKrw,
      long vatKrw) {}

  record IssueResult(String providerRef) {}
}
