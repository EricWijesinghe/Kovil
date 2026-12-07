package com.kovil.priceprotect.internal;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Pure rules: claim window, monthly cap, credit amount. */
final class PriceProtectionPolicy {

  static final Duration WINDOW = Duration.ofDays(7);
  static final long MONTHLY_CAP_KRW = 100_000L;
  static final ZoneId MONTH_ZONE = ZoneId.of("Asia/Seoul");

  private PriceProtectionPolicy() {}

  static Instant windowStart(Instant now) {
    return now.minus(WINDOW);
  }

  static Instant monthStart(Instant now) {
    return now.atZone(MONTH_ZONE).withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS).toInstant();
  }

  /** True when the price went down. */
  static boolean isDrop(long before, long after) {
    return after < before;
  }

  /** Line gap times qty, capped by what remains of the buyer's monthly allowance. */
  static long creditFor(long paidUnit, long currentUnit, int qty, long usedThisMonth) {
    if (!isDrop(paidUnit, currentUnit)) {
      return 0L;
    }
    long gap = (paidUnit - currentUnit) * qty;
    long remaining = Math.max(0L, MONTHLY_CAP_KRW - usedThisMonth);
    return Math.min(gap, remaining);
  }
}
