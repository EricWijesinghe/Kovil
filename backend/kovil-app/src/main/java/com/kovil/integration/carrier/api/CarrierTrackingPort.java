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

  /**
   * Whether the carrier's tracking knows this waybill, scanned or not. Checked before a seller
   * group may turn SHIPPED (BR-18), so a mistyped number is refused at entry.
   *
   * @throws CarrierUnavailableException when the lookup itself fails (not when the number is
   *     unknown)
   */
  boolean exists(CarrierCode carrier, String trackingNo);
}
