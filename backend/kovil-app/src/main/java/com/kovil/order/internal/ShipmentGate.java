package com.kovil.order.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Checks a waybill before a seller order may move to SHIPPED: known carrier, well-formed number,
 * not already used by another seller order, and found by the carrier lookup.
 */
@Component
class ShipmentGate {

  static final Pattern TRACKING_NO = Pattern.compile("^[A-Za-z0-9-]{4,40}$");

  private final OrderRepository repo;
  private final CarrierTrackingPort tracking;

  ShipmentGate(OrderRepository repo, CarrierTrackingPort tracking) {
    this.repo = repo;
    this.tracking = tracking;
  }

  /** Returns the carrier's enum name, the form stored on the seller order. */
  String check(UUID sellerOrderId, String carrierCode, String trackingNo) {
    CarrierCode carrier = carrier(carrierCode);
    if (!TRACKING_NO.matcher(trackingNo).matches()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "trackingNo format invalid");
    }
    if (repo.trackingTakenElsewhere(carrier.name(), trackingNo, sellerOrderId)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.TRACKING_DUPLICATE,
          "Tracking number already used by another order");
    }
    lookup(carrier, trackingNo);
    return carrier.name();
  }

  private void lookup(CarrierCode carrier, String trackingNo) {
    try {
      tracking.track(carrier, trackingNo);
    } catch (CarrierUnavailableException e) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.TRACKING_LOOKUP_FAILED,
          "Tracking number not found at the carrier");
    }
  }

  private static CarrierCode carrier(String code) {
    try {
      return CarrierCode.valueOf(code);
    } catch (IllegalArgumentException e) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "carrierCode is not a supported carrier");
    }
  }
}
