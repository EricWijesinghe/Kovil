package com.kovil.returns.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.returns.api.ReturnStatus;
import java.util.UUID;

/** Partial update of a return_request. Null fields keep their stored value. */
record ReturnUpdate(
    ReturnStatus status,
    String rejectReason,
    CarrierCode pickupCarrier,
    String pickupTrackingNo,
    String inspectionNote,
    Long refundAmountKrw,
    UUID replacementLineId,
    CarrierCode exchangeCarrier,
    String exchangeTrackingNo) {

  static ReturnUpdate to(ReturnStatus status) {
    return new ReturnUpdate(status, null, null, null, null, null, null, null, null);
  }
}
