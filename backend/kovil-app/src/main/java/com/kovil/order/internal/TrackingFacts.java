package com.kovil.order.internal;

import java.time.Instant;
import java.util.UUID;

/**
 * One seller order's invoice facts, read once and classified by {@link TrackingAnomaly}.
 *
 * @param paidAt order payment time (null if never paid)
 * @param shippedAt invoice entry time (seller_orders.shipped_at)
 * @param shipmentStatus latest shipment status, null when no shipment row exists
 * @param collected true when the carrier reported a pickup or transit event
 * @param trackingUses number of seller orders sharing this tracking number (0 when none)
 * @param holdReleased staff cleared the delivered-without-pickup hold after the seller explained
 */
record TrackingFacts(
    UUID sellerOrderId,
    String orderNo,
    long sellerId,
    OrderState status,
    Instant paidAt,
    Instant shippedAt,
    String trackingNo,
    String shipmentStatus,
    boolean collected,
    int trackingUses,
    java.util.UUID sellerPublicId,
    boolean holdReleased) {}
