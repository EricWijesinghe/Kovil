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

  /** part / whole as a percent rounded to one decimal; 0 when whole is not positive. */
  static double ratePercent(long part, long whole) {
    if (whole <= 0) {
      return 0.0;
    }
    return Math.round(part * 1000.0 / whole) / 10.0;
  }

  /** True when this warning brings the cumulative total to the exposure-block threshold. */
  static boolean exposureBlockDue(long warningsIncludingNew) {
    return warningsIncludingNew >= WARNINGS_BEFORE_EXPOSURE_BLOCK;
  }

  static Instant exposureBlockedUntil(Instant now) {
    return now.plus(EXPOSURE_BLOCK_WINDOW);
  }
}
