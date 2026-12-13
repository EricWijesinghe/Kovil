package com.kovil.seller.api;

import java.util.Collection;
import java.util.UUID;

/**
 * Port for pricing and cart display: the shipping a buyer pays to one seller. Implemented in the
 * seller module.
 */
public interface SellerShippingFees {

  /**
   * Shipping quote for one seller sub-total. A seller without store settings quotes a zero fee and
   * no free-shipping threshold.
   */
  ShippingQuote quote(long sellerId, long subtotalKrw);

  /**
   * Quote for a group of products. A product may carry its own 배송비 (registration step 1); the group
   * pays its highest line fee, a line without its own fee counting as the store fee, and the
   * store's free-shipping threshold still applies to the whole group.
   */
  ShippingQuote quote(long sellerId, long subtotalKrw, Collection<UUID> productIds);

  /**
   * Whole KRW fee, and the sub-total at which it becomes free (null when the seller offers no free
   * shipping).
   */
  record ShippingQuote(long feeKrw, Long freeShippingMinKrw) {}
}
