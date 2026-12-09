package com.kovil.settlement.internal;

import java.util.List;

/**
 * Splits the buyer discount Kovil bears (coupon and point cover) across the seller lines of one
 * order, in proportion to each line's gross. The last line takes the rounding remainder, so the
 * shares always sum to the total.
 */
final class CouponPointCoverage {

  private CouponPointCoverage() {}

  static long[] shares(long remainderKrw, List<Long> grossKrw) {
    long grossSum = grossKrw.stream().mapToLong(Long::longValue).sum();
    long[] shares = new long[grossKrw.size()];
    long assigned = 0L;
    for (int i = 0; i < shares.length; i++) {
      boolean last = i == shares.length - 1;
      if (last) {
        shares[i] = remainderKrw - assigned;
      } else {
        shares[i] =
            grossSum == 0 ? 0L : Math.multiplyExact(remainderKrw, grossKrw.get(i)) / grossSum;
      }
      assigned += shares[i];
    }
    return shares;
  }
}
