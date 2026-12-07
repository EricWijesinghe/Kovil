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
   * Reserves the deal quota for every SKU in {@code qtyBySku}, all of which must have an active
   * deal for this buyer. Throws 422 when one does not (ended, sold out, or limit reached), or when
   * the per-user limit is exceeded.
   */
  void reserve(UUID orderId, long buyerId, Map<Long, Integer> qtyBySku);

  /** Moves the order's reservations to sold once payment is confirmed. Idempotent. */
  void confirm(UUID orderId);

  /** Returns the order's reservations to the deal, for failure, timeout or cancel. Idempotent. */
  void release(UUID orderId);

  /**
   * Full return of one deal line: restores that SKU's sold units and the buyer's per-user quota.
   */
  void releaseLine(UUID orderId, long skuId);

  /**
   * Partial return of qty units of one deal line: those units go back to stock and the buyer quota.
   * The purchase keeps the rest. Full returns use {@link #releaseLine}.
   */
  void releaseQty(UUID orderId, long skuId, int qty);
}
