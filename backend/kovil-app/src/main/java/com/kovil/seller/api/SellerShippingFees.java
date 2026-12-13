package com.kovil.seller.api;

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

  /** Business days after payment within which the seller ships (store setting; default 2). */
  int dispatchDays(long sellerId);

  /**
   * Whole KRW fee, and the sub-total at which it becomes free (null when the seller offers no free
   * shipping).
   */
  record ShippingQuote(long feeKrw, Long freeShippingMinKrw) {}
}
