package com.kovil.order.api;

import java.util.Optional;

/**
 * Carrier rules for a waybill at entry. Implemented by the shipping module over the carrier
 * registry and tracking port, so the order module never depends on the carrier integration.
 */
public interface WaybillCheck {

  /**
   * The stored code (carrier enum name) for what the seller typed: the code in any case, a label or
   * a known alias such as {@code cj}. Empty when it is not a supported carrier.
   */
  Optional<String> carrierCode(String raw);

  /**
   * Asks the carrier's tracking whether it knows the waybill (BR-18).
   *
   * @param carrierCode a stored code returned by {@link #carrierCode(String)}
   * @throws IllegalArgumentException when {@code carrierCode} is not a stored code
   */
  TrackingLookup lookup(String carrierCode, String trackingNo);

  /** Outcome of a carrier lookup. */
  enum TrackingLookup {
    FOUND,
    NOT_FOUND,
    UNAVAILABLE
  }
}
