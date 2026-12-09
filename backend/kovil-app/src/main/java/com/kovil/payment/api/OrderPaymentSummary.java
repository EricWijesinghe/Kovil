package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/**
 * One payment of an order as staff see it. Money is KRW. canceledAt is null until a refund cancels
 * it.
 */
public record OrderPaymentSummary(
    UUID paymentId,
    String status,
    long amountKrw,
    long refundedKrw,
    boolean overseasCard,
    Instant canceledAt) {}
