package com.kovil.order.api;

/**
 * Checkout check for a points redemption. Loyalty implements it, so order depends on this API
 * instead of loyalty (which already listens to order events).
 */
public interface PointsRedemptionRule {

  /** Rejects a redemption below the minimum use or above the checkout cap; debits nothing. */
  void requireRedeemable(long points, long orderTotalKrw);
}
