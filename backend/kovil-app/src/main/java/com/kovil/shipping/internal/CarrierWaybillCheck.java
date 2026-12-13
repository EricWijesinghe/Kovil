package com.kovil.shipping.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.order.api.WaybillCheck;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Waybill entry checks over the carrier registry. */
@Component
class CarrierWaybillCheck implements WaybillCheck {

  @Override
  public Optional<String> carrierCode(String raw) {
    return CarrierCode.parse(raw).map(CarrierCode::name);
  }
}
