package com.kovil.integration.juso.internal;

import com.kovil.address.api.AddressSearchUnavailableException;
import java.time.Clock;
import java.time.Duration;
import java.util.function.Supplier;

/**
 * Minimal breaker: opens after {@code threshold} consecutive failures, rejects calls for {@code
 * openFor}, then lets one trial call through (half-open). Thread-safe via monitor. shortcut:
 * in-process state only, one breaker per replica; move to Resilience4j when the version catalog
 * carries it, or share state via Valkey before running more than one replica.
 */
final class CircuitBreaker {

  private final int threshold;
  private final Duration openFor;
  private final Clock clock;
  private int failures;
  private long openedAtMillis = -1L;
  private boolean trialInFlight;

  CircuitBreaker(int threshold, Duration openFor, Clock clock) {
    this.threshold = threshold;
    this.openFor = openFor;
    this.clock = clock;
  }

  <T> T call(Supplier<T> action) {
    permit();
    T result;
    try {
      result = action.get();
    } catch (RuntimeException e) {
      record(false);
      throw e;
    }
    record(true);
    return result;
  }

  private synchronized void permit() {
    if (openedAtMillis < 0) {
      return;
    }
    boolean cooledDown = clock.millis() - openedAtMillis >= openFor.toMillis();
    if (!cooledDown || trialInFlight) {
      throw new AddressSearchUnavailableException();
    }
    trialInFlight = true;
  }

  private synchronized void record(boolean success) {
    trialInFlight = false;
    if (success) {
      failures = 0;
      openedAtMillis = -1L;
      return;
    }
    failures++;
    if (failures >= threshold) {
      openedAtMillis = clock.millis();
    }
  }
}
