package com.kovil.penalties.internal;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Pure penalty rules. Every third warning starts a 14-day exposure restriction and resets the
 * count, so warnings are cumulative only until the next restriction.
 */
final class PenaltyPolicy {

  static final int THRESHOLD = 3;
  static final Duration RESTRICTION = Duration.ofDays(14);
  static final long SOLD_OUT_PERCENT_LIMIT = 5;

  private PenaltyPolicy() {}

  record Outcome(boolean restricted, Instant restrictedUntil, int warningsTowardNext) {}

  /** issuedAt must be sorted ascending. */
  static Outcome evaluate(List<Instant> issuedAt, Instant now) {
    int count = 0;
    Instant until = null;
    for (Instant at : issuedAt) {
      count++;
      if (count == THRESHOLD) {
        until = at.plus(RESTRICTION);
        count = 0;
      }
    }
    boolean restricted = until != null && until.isAfter(now);
    return new Outcome(restricted, restricted ? until : null, count);
  }

  /** Sold-out cancels above 5 percent of orders in the window raise a warning. */
  static boolean soldOutRateBreached(long soldOutCancels, long orders) {
    return orders > 0 && soldOutCancels * 100 > orders * SOLD_OUT_PERCENT_LIMIT;
  }
}
