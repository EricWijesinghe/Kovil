package com.kovil.integration.carrier.api;

import java.time.Instant;

/** Latest tracking state for one waybill. {@code lastEventAt} is the carrier's last scan time. */
public record TrackingSnapshot(CarrierStatus status, Instant lastEventAt) {}
