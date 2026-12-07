package com.kovil.shipping.api;

import java.time.Instant;
import java.util.UUID;

/** Automatic 구매확정 after the confirmation window (A12, default 7 days after delivery). */
public record PurchaseConfirmed(UUID orderId, UUID sellerOrderId, Instant confirmedAt) {}
