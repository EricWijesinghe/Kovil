package com.kovil.returns.internal;

import java.time.Instant;
import java.util.UUID;

/** An order line as the returns module needs it, plus its seller order's delivery state. */
record ReturnLine(
    UUID id,
    UUID orderId,
    UUID sellerOrderId,
    long sellerId,
    String sellerStatus,
    Instant deliveredAt,
    long skuId,
    long productId,
    long unitPriceKrw,
    int qty) {}
