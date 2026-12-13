package com.kovil.shipping.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import com.kovil.order.api.WaybillCheck;
import com.kovil.shipping.api.TrackingNumbers;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Waybill entry checks over the carrier registry and the tracking port. */
@Component
class CarrierWaybillCheck implements WaybillCheck {

  private final CarrierTrackingPort carriers;

  CarrierWaybillCheck(CarrierTrackingPort carriers) {
    this.carriers = carriers;
  }

  @Override
  public Optional<String> carrierCode(String raw) {
    return CarrierCode.parse(raw).map(CarrierCode::name);
  }

  @Override
  public TrackingLookup lookup(String carrierCode, String trackingNo) {
    CarrierCode carrier = CarrierCode.valueOf(carrierCode);
    if (!TrackingNumbers.isValid(trackingNo)) {
      return TrackingLookup.NOT_FOUND;
    }
    try {
      return carriers.exists(carrier, trackingNo) ? TrackingLookup.FOUND : TrackingLookup.NOT_FOUND;
    } catch (CarrierUnavailableException e) {
      return TrackingLookup.UNAVAILABLE;
    }
  }
}
