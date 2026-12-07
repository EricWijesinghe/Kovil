package com.kovil.taxinvoice.internal;

import java.time.Instant;
import java.util.UUID;

/** One cash_receipt row. identityNo is non-null only while the row is PENDING. */
record CashReceiptRow(
    UUID id,
    UUID orderId,
    long buyerId,
    long amountKrw,
    String purpose,
    String identityMasked,
    String identityNo,
    String status,
    int attempts,
    Instant nextAttemptAt,
    String providerRef,
    String receiptUrl,
    String lastError) {}
