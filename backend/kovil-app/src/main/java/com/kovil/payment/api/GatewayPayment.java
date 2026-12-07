package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/** The PG's view of a payment, already parsed. {@code status} is the raw PG status string. */
public record GatewayPayment(
    String paymentKey,
    UUID orderId,
    String status,
    long totalAmountKrw,
    String method,
    Instant approvedAt) {}
