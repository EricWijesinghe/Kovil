package com.kovil.returns.internal;

import static com.kovil.returns.api.ReturnStatus.APPROVED;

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
    String returnAddress,
    Long returnFeeKrw) {

  ReturnUpdate(
      ReturnStatus status,
      String rejectReason,
      CarrierCode pickupCarrier,
      String pickupTrackingNo,
      String inspectionNote,
      Long refundAmountKrw,
      UUID replacementLineId) {
    this(
        status,
        rejectReason,
        pickupCarrier,
        pickupTrackingNo,
        inspectionNote,
        refundAmountKrw,
        replacementLineId,
        null,
        null);
  }

  static ReturnUpdate to(ReturnStatus status) {
    return new ReturnUpdate(status, null, null, null, null, null, null);
  }

  /** Approval snapshots the seller's return address and fee for the buyer. */
  static ReturnUpdate approved(String returnAddress, long returnFeeKrw) {
    return new ReturnUpdate(
        APPROVED, null, null, null, null, null, null, returnAddress, returnFeeKrw);
  }
}
