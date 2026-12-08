package com.kovil.loyalty.api;

import java.util.UUID;

/** Checkout and return port for the order and returns modules. Points are KRW (1 point = ₩1). */
public interface LoyaltyApi {

  /**
   * Spends points against an order. Retry-safe per order. Rejects amounts above the checkout cap
   * (share of the order total) and balances below the amount.
   */
  void spendAtCheckout(long buyerId, UUID orderId, long points, long orderTotalKrw);

  /**
   * Checks a redemption against the minimum use and the checkout cap that spend enforces, without
   * debiting anything. Checkout quotes call it so the buyer sees the same rule up front.
   */
  void requireRedeemable(long points, long orderTotalKrw);

  /**
   * Points a return of returnedKrw would claw back (earned) and restore (spent), with the same math
   * the reversal listener applies. Read-only: used by the return quote.
   */
  PointsReversal previewReversal(long buyerId, UUID orderId, long returnedKrw);

  record PointsReversal(long earnClawbackKrw, long spendRestoreKrw) {}
}
