package com.kovil.shared.ratelimit;

import java.time.Duration;

/** A token bucket: {@code capacity} requests refilled evenly over {@code window}. */
public record RateRule(String name, long capacity, Duration window) {

  public RateRule {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("rate rule name is required");
    }
    if (capacity < 1 || window == null || window.isZero() || window.isNegative()) {
      throw new IllegalArgumentException(
          "rate rule " + name + " needs capacity >= 1 and window > 0");
    }
  }
}
