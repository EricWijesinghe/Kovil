package com.kovil.shipping.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import com.kovil.order.api.WaybillLookup;
import org.springframework.stereotype.Component;

/** Waybill check against the carrier tracking API. */
@Component
class CarrierWaybillLookup implements WaybillLookup {

  private final CarrierTrackingPort carriers;

  CarrierWaybillLookup(CarrierTrackingPort carriers) {
    this.carriers = carriers;
  }

  @Override
  public Verdict verify(String carrierCode, String trackingNo) {
    CarrierCode code;
    try {
      code = CarrierCode.valueOf(carrierCode);
    } catch (IllegalArgumentException e) {
      return Verdict.UNKNOWN_CARRIER;
    }
    try {
      carriers.track(code, trackingNo);
      return Verdict.OK;
    } catch (CarrierUnavailableException e) {
      return Verdict.LOOKUP_FAILED;
    }
  }
}
