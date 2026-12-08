package com.kovil.inventory.api;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Stock holds for checkout. A hold is a 15-minute TTL until payment commits or it is released. */
public interface InventoryApi {

  String OUT_OF_STOCK = "OUT_OF_STOCK";

  /** Sellable quantity now (on hand minus held). Zero for unknown SKUs. */
  int available(long skuId);

  /**
   * Holds every line or none. Throws {@code ApiException} (409 OUT_OF_STOCK) when any line lacks
   * stock; the caller's transaction then rolls back the lines already taken.
   */
  void hold(UUID orderId, Map<Long, Integer> qtyBySku, Instant expiresAt);

  /**
   * Extends the live hold of an order to a new expiry. Throws {@code ApiException} (409
   * OUT_OF_STOCK) when any line's hold has already lapsed or been released, so nothing is paid for
   * lost stock.
   */
  void renewHold(UUID orderId, Map<Long, Integer> qtyBySku, Instant expiresAt);

  /** Payment captured: HELD becomes COMMITTED and on hand drops. False when no hold is live. */
  boolean commit(UUID orderId);

  /**
   * Seller stock edit. Throws {@code ApiException} (409) when the new on-hand count would fall
   * below units already held by live checkouts.
   */
  void setOnHand(long skuId, int onHand);

  /** Releases HELD lines, or returns COMMITTED lines to on-hand stock. Idempotent. */
  void release(UUID orderId);
}
