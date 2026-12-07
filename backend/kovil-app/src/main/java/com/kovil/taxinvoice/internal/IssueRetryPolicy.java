package com.kovil.taxinvoice.internal;

import java.time.Duration;
import java.time.Instant;

/** Exponential backoff for provider calls: 2, 4, 8, 16 minutes after failures 1 to 4. */
final class IssueRetryPolicy {

  static final int MAX_ATTEMPTS = 5;
  private static final int MAX_ERROR = 500;

  private IssueRetryPolicy() {}

  static Instant nextAttempt(Instant now, int attempts) {
    return now.plus(Duration.ofMinutes(1L << Math.min(attempts, 6)));
  }

  static boolean exhausted(int attempts) {
    return attempts >= MAX_ATTEMPTS;
  }

  static String describe(RuntimeException e) {
    String text = e.getClass().getSimpleName() + ": " + e.getMessage();
    return text.length() > MAX_ERROR ? text.substring(0, MAX_ERROR) : text;
  }
}
