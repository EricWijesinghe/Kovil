package com.kovil.integration.carrier.api;

import java.time.Instant;

/**
 * Latest tracking state for one waybill. {@code lastEventAt} is the carrier's last scan time;
 * {@code location} is the scan place, null when the carrier does not report one.
 */
public record TrackingSnapshot(CarrierStatus status, Instant lastEventAt, String location) {}
