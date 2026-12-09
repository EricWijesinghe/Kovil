package com.kovil.integration.carrier.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierStatus;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.TrackingSnapshot;
import com.kovil.shared.config.NonProdAdapters;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Deterministic stand-in. Waybills ending in "D" report DELIVERED, all others IN_TRANSIT. shortcut:
 * no real carrier data, replace with the vendor adapter once the tracking contract (SmartTracker or
 * Delivery Tracker, unverified) is signed.
 */
@Component
@ConditionalOnProperty(
    name = "kovil.carrier.tracking.provider",
    havingValue = "mock",
    matchIfMissing = true)
class MockCarrierTrackingAdapter implements CarrierTrackingPort {

  private static final String DELIVERED_SUFFIX = "D";
  private static final String UNKNOWN_PREFIX = "00";

  private final Clock clock;

  MockCarrierTrackingAdapter(Clock clock, Environment environment) {
    NonProdAdapters.refuseInProd(environment, "mock carrier tracking adapter");
    this.clock = clock;
  }

  @Override
  public TrackingSnapshot track(CarrierCode carrier, String trackingNo) {
    CarrierStatus status =
        trackingNo.endsWith(DELIVERED_SUFFIX) ? CarrierStatus.DELIVERED : CarrierStatus.IN_TRANSIT;
    return new TrackingSnapshot(status, clock.instant());
  }

  /**
   * shortcut: waybills starting with "00" are unknown, all others exist; replace with vendor
   * lookup.
   */
  @Override
  public boolean exists(CarrierCode carrier, String trackingNo) {
    return !trackingNo.startsWith(UNKNOWN_PREFIX);
  }
}
