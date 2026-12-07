package com.kovil.integration.juso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.address.api.AddressSearchUnavailableException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class CircuitBreakerTest {

  private static final Duration OPEN_FOR = Duration.ofSeconds(30);

  private final MovableClock clock = new MovableClock();
  private final CircuitBreaker breaker = new CircuitBreaker(2, OPEN_FOR, clock);

  @Test
  void opensAfterThresholdAndRejectsWithoutCalling() {
    failOnce();
    failOnce();
    int[] calls = {0};

    assertThatThrownBy(() -> breaker.call(() -> calls[0]++))
        .isInstanceOf(AddressSearchUnavailableException.class);
    assertThat(calls[0]).isZero();
  }

  @Test
  void allowsOneTrialAfterCoolDownAndClosesOnSuccess() {
    failOnce();
    failOnce();
    clock.advance(OPEN_FOR);

    assertThat(breaker.call(() -> "ok")).isEqualTo("ok");
    assertThat(breaker.call(() -> "again")).isEqualTo("again");
  }

  @Test
  void failedTrialReopensTheBreaker() {
    failOnce();
    failOnce();
    clock.advance(OPEN_FOR);
    failOnce();

    assertThatThrownBy(() -> breaker.call(() -> "blocked"))
        .isInstanceOf(AddressSearchUnavailableException.class);
  }

  private void failOnce() {
    try {
      breaker.call(
          () -> {
            throw new AddressSearchUnavailableException();
          });
    } catch (AddressSearchUnavailableException expected) {
      // counted as a failure by the breaker
    }
  }

  /** Clock whose time only moves when a test says so. */
  private static final class MovableClock extends Clock {

    private Instant now = Instant.parse("2026-01-01T00:00:00Z");

    void advance(Duration by) {
      now = now.plus(by);
    }

    @Override
    public ZoneOffset getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(java.time.ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now;
    }
  }
}
