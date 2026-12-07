package com.kovil.timedeal.api;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Checkout port for time deals. Order calls it inside the checkout transaction, so a reservation
 * rolls back with a failed order. Prices are keyed by catalog SKU id.
 */
public interface TimeDealApi {

  /** Deal prices (KRW per unit) for the SKUs with an active deal this buyer may still buy. */
  Map<Long, Long> activeDealPrices(long buyerId, Collection<Long> skuIds);

  /**
   * Reserves the deal quota for the SKUs in {@code qtyBySku} that have an active deal. Throws 422
   * when a deal is sold out or the buyer would exceed the per-user limit.
   */
  void reserve(UUID orderId, long buyerId, Map<Long, Integer> qtyBySku);

  /** Moves the order's reservations to sold once payment is confirmed. Idempotent. */
  void confirm(UUID orderId);

  /** Returns the order's reservations to the deal, for failure, timeout or cancel. Idempotent. */
  void release(UUID orderId);
}
