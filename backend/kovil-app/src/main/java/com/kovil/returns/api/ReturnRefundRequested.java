package com.kovil.returns.api;

import java.time.Instant;
import java.util.UUID;

/**
 * An inspected RETURN passed. The payment module (P4/P5) consumes this to refund amountKrw, which
 * is unit price times returned qty. Shipping and discount shares are not included (see the returns
 * notes in the handoff).
 */
public record ReturnRefundRequested(
    UUID returnId,
    UUID orderId,
    UUID sellerOrderId,
    long buyerId,
    long amountKrw,
    ReturnReason reason,
    Instant requestedAt) {}
