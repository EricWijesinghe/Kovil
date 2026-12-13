package com.kovil.order.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.order.api.WaybillCheck;
import java.util.Optional;

/** Real carrier code rules; the carrier lookup answers whatever the test set. */
final class FakeWaybillCheck implements WaybillCheck {

  private TrackingLookup answer = TrackingLookup.FOUND;

  void answer(TrackingLookup next) {
    answer = next;
  }

  @Override
  public Optional<String> carrierCode(String raw) {
    return CarrierCode.parse(raw).map(CarrierCode::name);
  }

  @Override
  public TrackingLookup lookup(String carrierCode, String trackingNo) {
    return answer;
  }
}
