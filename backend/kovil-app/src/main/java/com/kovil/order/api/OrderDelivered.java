package com.kovil.order.api;

import java.time.Instant;
import java.util.UUID;

/** A seller order's waybill reached DELIVERED. Starts the return window and the 구매확정 clock. */
public record OrderDelivered(UUID orderId, UUID sellerOrderId, Instant deliveredAt, long buyerId) {}
