package com.kovil.shipping.api;

import java.time.Instant;

/** One tracking step of a waybill: when and where the carrier recorded it. */
public record ShipmentEventView(ShipmentStatus status, Instant occurredAt, String location) {}
