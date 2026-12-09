package com.kovil.order.api;

/**
 * Carrier lookup for a waybill at entry. Implemented by the shipping module over the carrier port,
 * so the order module never depends on the carrier integration.
 */
public interface TrackingNumberCheck {

  /** {@code carrierCode} is the upper-case carrier enum name. */
  TrackingLookup lookup(String carrierCode, String trackingNo);

  enum TrackingLookup {
    FOUND,
    NOT_FOUND,
    UNAVAILABLE,
    UNSUPPORTED_CARRIER
  }
}
