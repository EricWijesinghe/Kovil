package com.kovil.integration.carrier.internal;

import com.kovil.integration.carrier.api.CarrierStatus;

/** Maps Delivery Tracker status codes (UNVERIFIED names) onto the vendor-neutral enum. */
final class DeliveryTrackerStatusMapper {

  private DeliveryTrackerStatusMapper() {}

  static CarrierStatus normalize(String code) {
    return switch (code) {
      case "DELIVERED" -> CarrierStatus.DELIVERED;
      case "OUT_FOR_DELIVERY" -> CarrierStatus.OUT_FOR_DELIVERY;
      case "EXCEPTION", "ATTEMPT_FAIL" -> CarrierStatus.EXCEPTION;
      // shortcut: unknown or pre-pickup codes map to IN_TRANSIT (never DELIVERED, so no false
      // auto-confirm), upgrade when the full status list is verified against the vendor schema.
      default -> CarrierStatus.IN_TRANSIT;
    };
  }
}
