package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.PayoutView;

/** Maps internal payout rows to the public view. Internal ids never leave the module. */
final class PayoutViews {

  private PayoutViews() {}

  static PayoutView of(PayoutRow row) {
    return new PayoutView(
        row.id(),
        row.sellerPublicId(),
        row.amountKrw(),
        row.status(),
        row.proposedBy(),
        row.approvedBy(),
        row.proposedAt(),
        row.decidedAt());
  }
}
