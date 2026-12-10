package com.kovil.order.api;

import java.util.UUID;

/** The job confirmed a delivered seller order after the window; the buyer is told once. */
public record PurchaseAutoConfirmed(UUID orderId, UUID sellerOrderId, long buyerId) {}
