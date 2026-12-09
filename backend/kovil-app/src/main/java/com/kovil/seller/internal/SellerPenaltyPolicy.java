package com.kovil.seller.internal;

import java.time.Duration;
import java.time.Instant;

/**
 * Pure seller penalty rules (spec 2.13 sold-out rule, S-31). No I/O, so every branch is
 * unit-tested.
 */
final class SellerPenaltyPolicy {

  /** Sold-out cancellations above this share of orders in the window raise a warning. */
  static final int SOLD_OUT_PERCENT_LIMIT = 5;

  static final int PERCENT = 100;

  /** Cumulative warnings that restrict new product exposure. */
  static final int WARNINGS_BEFORE_EXPOSURE_BLOCK = 3;

  static final Duration EXPOSURE_BLOCK_WINDOW = Duration.ofDays(14);

  private SellerPenaltyPolicy() {}

  /**
   * True when sold-out cancellations strictly exceed 5% of orders. Integer math avoids float
   * rounding at the boundary. Shortcut: caller supplies the 30-day counts, the daily job owns the
   * window.
   */
  static boolean soldOutRateExceeded(long soldOutCancels, long orders) {
    if (orders <= 0 || soldOutCancels <= 0) {
      return false;
    }
    return soldOutCancels * PERCENT > orders * SOLD_OUT_PERCENT_LIMIT;
  }

  /** Sold-out share of orders in percent, one decimal place. 0 when there are no orders. */
  static double soldOutRatePercent(long soldOutCancels, long orders) {
    if (orders <= 0) {
      return 0.0;
    }
    return Math.round(soldOutCancels * 1000.0 / orders) / 10.0;
  }

  /** True when this warning brings the cumulative total to the exposure-block threshold. */
  static boolean exposureBlockDue(long warningsIncludingNew) {
    return warningsIncludingNew >= WARNINGS_BEFORE_EXPOSURE_BLOCK;
  }

  static Instant exposureBlockedUntil(Instant now) {
    return now.plus(EXPOSURE_BLOCK_WINDOW);
  }
}
