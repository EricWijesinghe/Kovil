package com.kovil.shipping.api;

import com.kovil.integration.carrier.api.CarrierStatus;

/** Shipment lifecycle as the buyer sees it. REGISTERED means no carrier scan yet. */
public enum ShipmentStatus {
  REGISTERED,
  IN_TRANSIT,
  OUT_FOR_DELIVERY,
  DELIVERED,
  EXCEPTION;

  public static ShipmentStatus from(CarrierStatus carrierStatus) {
    return switch (carrierStatus) {
      case IN_TRANSIT -> IN_TRANSIT;
      case OUT_FOR_DELIVERY -> OUT_FOR_DELIVERY;
      case DELIVERED -> DELIVERED;
      case EXCEPTION -> EXCEPTION;
    };
  }
}
