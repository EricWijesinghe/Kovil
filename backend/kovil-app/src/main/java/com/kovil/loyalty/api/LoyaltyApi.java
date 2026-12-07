package com.kovil.loyalty.api;

import java.util.UUID;

/** Checkout port for the order module. Points are KRW-denominated (1 point = ₩1). */
public interface LoyaltyApi {

  /**
   * Spends points against an order. Retry-safe per order. Rejects amounts above the checkout cap
   * (share of the order total) and balances below the amount.
   */
  void spendAtCheckout(long buyerId, UUID orderId, long points, long orderTotalKrw);
}
