package com.kovil.ads;

import java.math.BigInteger;
import java.time.Duration;
import java.time.Instant;

/** Budget pacing: how much of the budget a campaign may have spent by {@code now}. */
public final class Pacing {

  private Pacing() {}

  /**
   * EVEN spreads the budget linearly across the flight; ASAP allows the full budget at once. Uses
   * exact integer math so large budgets do not overflow or round.
   */
  public static long allowedSpendKrw(
      long budgetKrw, Instant start, Instant end, Instant now, boolean even) {
    if (!even || !now.isBefore(end)) {
      return budgetKrw;
    }
    if (!now.isAfter(start)) {
      return 0L;
    }
    BigInteger total = BigInteger.valueOf(Duration.between(start, end).toMillis());
    BigInteger elapsed = BigInteger.valueOf(Duration.between(start, now).toMillis());
    return BigInteger.valueOf(budgetKrw).multiply(elapsed).divide(total).longValueExact();
  }
}
