package com.kovil.taxinvoice.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One tax_invoice row as the service and the issuer see it. */
record InvoiceRow(
    UUID id,
    String kind,
    String sourceKey,
    long partyUserId,
    String counterpartyBrn,
    String counterpartyName,
    String counterpartyCeo,
    String counterpartyEmail,
    long supplyKrw,
    long vatKrw,
    LocalDate issueDate,
    String status,
    int attempts,
    Instant nextAttemptAt,
    String providerRef,
    String lastError) {

  long totalKrw() {
    return supplyKrw + vatKrw;
  }
}
