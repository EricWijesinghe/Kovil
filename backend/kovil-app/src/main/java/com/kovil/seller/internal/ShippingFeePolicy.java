package com.kovil.seller.internal;

/**
 * Buyer-facing shipping fee for one seller's sub-total, in whole KRW. Free at or above the
 * threshold.
 */
final class ShippingFeePolicy {

  private ShippingFeePolicy() {}

  /** Null threshold means the seller offers no free shipping. */
  static long feeFor(long subtotalKrw, long baseFeeKrw, Long freeShippingMinKrw) {
    if (freeShippingMinKrw != null && subtotalKrw >= freeShippingMinKrw) {
      return 0L;
    }
    return baseFeeKrw;
  }
}
