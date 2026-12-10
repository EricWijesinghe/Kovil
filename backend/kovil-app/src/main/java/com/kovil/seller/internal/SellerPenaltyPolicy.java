package com.kovil.seller.internal;

import java.time.Duration;
import java.time.Instant;

/**
 * Pure seller penalty rules (spec 2.13 sold-out rule, S-31). No I/O, so every branch is
 * unit-tested.
 */
final class SellerPenaltyPolicy {

  /**
   * Sold-out cancellations above this share of orders in the window raise a warning (report 판-03).
   */
  static final int SOLD_OUT_PERCENT_LIMIT = 10;

  static final Duration SOLD_OUT_WINDOW = Duration.ofDays(30);

  static final int PERCENT = 100;

  /** Cumulative warnings that restrict new product exposure. */
  static final int WARNINGS_BEFORE_EXPOSURE_BLOCK = 3;

  static final Duration EXPOSURE_BLOCK_WINDOW = Duration.ofDays(14);

  private SellerPenaltyPolicy() {}

  /**
   * True when sold-out cancellations strictly exceed 10% of orders. Integer math avoids float
   * rounding at the boundary. Caller supplies the 30-day counts.
   */
  static boolean soldOutRateExceeded(long soldOutCancels, long orders) {
    if (orders <= 0 || soldOutCancels <= 0) {
      return false;
    }
    return soldOutCancels * PERCENT > orders * SOLD_OUT_PERCENT_LIMIT;
  }

  /**
   * A warning is due when the rate is breached and no warning was issued inside the window, so one
   * breach yields one warning per 30 days. shortcut: per-day dedupe, upgrade to per-event if ops
   * asks.
   */
  static boolean warningDue(long soldOutCancels, long orders, boolean warnedInWindow) {
    return !warnedInWindow && soldOutRateExceeded(soldOutCancels, orders);
  }

  /** Mean first-reply time in hours, one decimal; null when there were no replies. */
  static Double averageResponseHours(double totalSeconds, long replies) {
    if (replies <= 0) {
      return null;
    }
    return Math.round(totalSeconds * 10.0 / replies / 3600.0) / 10.0;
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

  /**
   * True when the order missed its ship-by deadline: still unshipped past it, or shipped after it.
   * Shortcut: a seller-side view of the invoice deadline, no separate dispatch rule.
   */
  static boolean lateDispatch(Instant deadline, Instant shippedAt, Instant now) {
    if (shippedAt == null) {
      return !now.isBefore(deadline);
    }
    return shippedAt.isAfter(deadline);
  }

  static Instant exposureBlockedUntil(Instant now) {
    return now.plus(EXPOSURE_BLOCK_WINDOW);
  }
}
