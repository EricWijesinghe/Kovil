package com.kovil.integration.carrier.internal;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

/** Sliding one-minute window. Callers that get false back fail and retry on the next poll. */
final class CarrierCallLimiter {

  private static final Duration WINDOW = Duration.ofMinutes(1);

  private final int maxCalls;
  private final Clock clock;
  private final Deque<Instant> calls = new ArrayDeque<>();

  CarrierCallLimiter(int maxCalls, Clock clock) {
    this.maxCalls = maxCalls;
    this.clock = clock;
  }

  synchronized boolean tryAcquire() {
    Instant now = clock.instant();
    Instant cutoff = now.minus(WINDOW);
    while (!calls.isEmpty() && calls.peekFirst().isBefore(cutoff)) {
      calls.pollFirst();
    }
    if (calls.size() >= maxCalls) {
      return false;
    }
    calls.addLast(now);
    return true;
  }
}
