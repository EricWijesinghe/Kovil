package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/**
 * One payment on an order with its Toss receipt links. A link is null when Toss issued none. Card
 * brand and last four digits are null for other methods and for payments approved before they were
 * stored.
 */
public record PaymentReceipt(
    UUID paymentId,
    String method,
    long amountKrw,
    Instant approvedAt,
    String status,
    String cardReceiptUrl,
    String cashReceiptUrl,
    String cardBrand,
    String cardLast4) {}
