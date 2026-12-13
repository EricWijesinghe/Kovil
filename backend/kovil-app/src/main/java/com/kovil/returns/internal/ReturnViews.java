package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnDtos.ReturnView;

/** Maps stored rows to the API view. Buyer id and photo keys never leave the module. */
final class ReturnViews {

  private ReturnViews() {}

  static ReturnView of(ReturnRow r) {
    return of(r, null, null);
  }

  static ReturnView of(ReturnRow r, Integer photoCount, String buyerNameMasked) {
    return new ReturnView(
        r.id(),
        r.orderId(),
        r.sellerOrderId(),
        r.orderLineId(),
        r.kind(),
        r.reason(),
        r.qty(),
        r.status(),
        r.refundAmountKrw(),
        r.replacementLineId(),
        r.pickupCarrier(),
        r.pickupTrackingNo(),
        r.requestedAt(),
        r.sellerId(),
        r.rejectReason(),
        r.helpRequestedAt(),
        r.helpRequestedAt() == null
            ? null
            : BusinessDays.helpEscalationDue(r.helpRequestedAt(), BusinessDays.NO_HOLIDAYS),
        r.returnAddress(),
        r.returnFeeKrw(),
        r.reasonNote(),
        photoCount,
        buyerNameMasked,
        r.exchangeCarrier(),
        r.exchangeTrackingNo(),
        r.exchangeShippedAt());
  }
}
