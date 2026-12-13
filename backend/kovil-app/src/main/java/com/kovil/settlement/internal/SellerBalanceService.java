package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.BalanceView;
import org.springframework.stereotype.Service;

/** Caller's own balance. Callers pass the principal's user id only, never a request parameter. */
@Service
public class SellerBalanceService {

  private final LedgerRepository ledger;
  private final PayoutRepository payouts;
  private final SettlementRepository settlement;

  SellerBalanceService(
      LedgerRepository ledger, PayoutRepository payouts, SettlementRepository settlement) {
    this.ledger = ledger;
    this.payouts = payouts;
    this.settlement = settlement;
  }

  public BalanceView balance(long userId) {
    return new BalanceView(
        ledger.payableKrw(userId),
        payouts.sumByStatuses(userId, "PROPOSED", "APPROVED"),
        settlement.pendingPayableKrw(userId),
        payouts.sumByStatuses(userId, "SENT", "COMPLETED"));
  }
}
