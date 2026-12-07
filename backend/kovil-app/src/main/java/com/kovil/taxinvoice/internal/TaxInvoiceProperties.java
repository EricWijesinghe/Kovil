package com.kovil.taxinvoice.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Platform supplier identity printed on invoices. Env: KOVIL_TAXINVOICE_SUPPLIER_BRN and friends.
 * Blank BRN means issuance refuses to run (nothing is sent to the provider).
 */
@ConfigurationProperties("kovil.taxinvoice")
public record TaxInvoiceProperties(String supplierBrn, String supplierName, String supplierCeo) {

  public TaxInvoiceProperties {
    supplierBrn = supplierBrn == null ? "" : supplierBrn;
    supplierName = supplierName == null ? "" : supplierName;
    supplierCeo = supplierCeo == null ? "" : supplierCeo;
  }
}
