package com.kovil.taxinvoice.api;

/** Permission codes for tax invoice endpoints. Mirrors V72 seed rows. */
public final class TaxInvoicePermissions {

  public static final String READ = "tax:invoice:read";
  public static final String RETRY = "tax:invoice:retry";
  public static final String STATEMENT_ISSUE = "tax:statement:issue";

  private TaxInvoicePermissions() {}
}
