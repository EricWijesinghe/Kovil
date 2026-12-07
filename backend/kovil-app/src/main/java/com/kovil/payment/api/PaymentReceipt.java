package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/** One payment on an order with its Toss receipt links; a link is null when Toss issued none. */
public record PaymentReceipt(
    UUID paymentId,
    String method,
    long amountKrw,
    Instant approvedAt,
    String status,
    String cardReceiptUrl,
    String cashReceiptUrl) {}
