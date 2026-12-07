package com.kovil.taxinvoice.api;

import java.util.UUID;

/** Request and response bodies for tax invoice, cash receipt and statement endpoints. */
public final class TaxInvoiceDtos {

  private TaxInvoiceDtos() {}

  public record B2bRequest(
      UUID orderId, String brn, String companyName, String ceoName, String email) {}

  public record CashReceiptRequest(UUID orderId, String purpose, String identityNo) {}

  public record InvoiceView(
      UUID id,
      String kind,
      String sourceKey,
      String status,
      long supplyKrw,
      long vatKrw,
      int attempts,
      String providerRef,
      String lastError) {}

  public record CashReceiptView(
      UUID id,
      UUID orderId,
      String status,
      long amountKrw,
      String purpose,
      String identityMasked,
      int attempts,
      String receiptUrl,
      String lastError) {}

  public record StatementRequest(String month) {}

  public record StatementResult(int created, int skipped) {}
}
