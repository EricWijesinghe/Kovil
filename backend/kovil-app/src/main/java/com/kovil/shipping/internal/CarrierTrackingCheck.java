package com.kovil.shipping.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import com.kovil.order.api.TrackingNumberCheck;
import org.springframework.stereotype.Component;

/** Entry-time waybill lookup over the carrier port. */
@Component
class CarrierTrackingCheck implements TrackingNumberCheck {

  private final CarrierTrackingPort carriers;

  CarrierTrackingCheck(CarrierTrackingPort carriers) {
    this.carriers = carriers;
  }

  @Override
  public TrackingLookup lookup(String carrierCode, String trackingNo) {
    CarrierCode carrier;
    try {
      carrier = CarrierCode.valueOf(carrierCode);
    } catch (IllegalArgumentException e) {
      return TrackingLookup.UNSUPPORTED_CARRIER;
    }
    try {
      return carriers.exists(carrier, trackingNo) ? TrackingLookup.FOUND : TrackingLookup.NOT_FOUND;
    } catch (CarrierUnavailableException e) {
      return TrackingLookup.UNAVAILABLE;
    }
  }
}
