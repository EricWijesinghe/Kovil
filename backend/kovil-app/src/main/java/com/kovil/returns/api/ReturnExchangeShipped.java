package com.kovil.returns.api;

import java.util.UUID;

/** A passed EXCHANGE recorded the exchange shipment; the buyer is told the tracking number. */
public record ReturnExchangeShipped(UUID returnId, long buyerId, UUID orderId, String trackingNo) {}
