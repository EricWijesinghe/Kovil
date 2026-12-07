package com.kovil.shipping.internal;

import java.time.Duration;

/** Tracking cadence and auto-confirmation constants (A12). */
final class ShippingPolicy {

  static final int DEFAULT_AUTO_CONFIRM_DAYS = 7;
  static final int BATCH_SIZE = 100;
  static final Duration POLL_INTERVAL = Duration.ofMinutes(30);
  static final Duration POLL_LEASE = Duration.ofMinutes(5);
  static final Duration BASE_BACKOFF = Duration.ofMinutes(1);
  static final Duration MAX_BACKOFF = Duration.ofHours(1);
  static final int MAX_BACKOFF_SHIFT = 6;

  private ShippingPolicy() {}

  /** Exponential backoff after a failed carrier call: 1, 2, 4 ... capped at MAX_BACKOFF. */
  static Duration backoff(int failures) {
    int shift = Math.min(Math.max(failures, 0), MAX_BACKOFF_SHIFT);
    Duration doubled = BASE_BACKOFF.multipliedBy(1L << shift);
    return doubled.compareTo(MAX_BACKOFF) > 0 ? MAX_BACKOFF : doubled;
  }
}
