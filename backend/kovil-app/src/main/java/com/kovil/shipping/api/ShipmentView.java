package com.kovil.shipping.api;

import com.kovil.integration.carrier.api.CarrierCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** One waybill of an order, as returned to the buyer. {@code events} run oldest first. */
public record ShipmentView(
    UUID id,
    CarrierCode carrier,
    String trackingNo,
    ShipmentStatus status,
    Instant deliveredAt,
    List<ShipmentEventView> events) {}
