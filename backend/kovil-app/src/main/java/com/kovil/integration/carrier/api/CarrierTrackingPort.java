package com.kovil.integration.carrier.api;

/**
 * Tracking lookups for shipments and return pickups. Implemented by the mock adapter until the
 * vendor (SmartTracker or Delivery Tracker) is chosen and its contract verified.
 */
public interface CarrierTrackingPort {

  /**
   * @throws CarrierUnavailableException when the vendor call fails
   */
  TrackingSnapshot track(CarrierCode carrier, String trackingNo);
}
