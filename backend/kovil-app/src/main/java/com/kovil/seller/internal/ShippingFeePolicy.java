package com.kovil.seller.internal;

import java.util.List;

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

  /**
   * Base fee of a product group: the highest line fee, where a line without its own fee (null) uses
   * the store fee. No lines means the store fee.
   */
  static long groupBaseFee(long storeFeeKrw, List<Long> lineFeesKrw) {
    if (lineFeesKrw.isEmpty()) {
      return storeFeeKrw;
    }
    long base = 0L;
    for (Long fee : lineFeesKrw) {
      base = Math.max(base, fee == null ? storeFeeKrw : fee);
    }
    return base;
  }
}
