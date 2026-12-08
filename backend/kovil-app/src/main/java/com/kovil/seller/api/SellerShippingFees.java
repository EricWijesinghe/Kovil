package com.kovil.seller.api;

/**
 * Port for order pricing: the shipping fee a buyer pays to one seller. Implemented in the seller
 * module.
 */
public interface SellerShippingFees {

  /**
   * Whole KRW. Zero when the seller has no store settings or the free-shipping threshold is met.
   */
  long shippingFeeKrw(long sellerId, long subtotalKrw);
}
