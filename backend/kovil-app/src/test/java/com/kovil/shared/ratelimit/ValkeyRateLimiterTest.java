package com.kovil.shared.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ValkeyRateLimiterTest {

  private static final RateRule RULE = new RateRule("login", 1, Duration.ofMinutes(1));

  @Test
  void disabledNeverCallsValkey() {
    List<String> calls = new ArrayList<>();
    ValkeyRateLimiter limiter =
        new ValkeyRateLimiter(
            (key, capacity, window) -> {
              calls.add(key);
              return 0L;
            },
            new Bucket4jRateLimiter(),
            false);

    limiter.consume("ip", RULE);

    assertThat(calls).isEmpty();
  }

  @Test
  void allowedWhenScriptReturnsZero() {
    ValkeyRateLimiter limiter =
        new ValkeyRateLimiter((k, c, w) -> 0L, new Bucket4jRateLimiter(), true);

    assertThatCode(() -> limiter.consume("ip", RULE)).doesNotThrowAnyException();
  }

  @Test
  void deniedRoundsRetryUpToWholeSeconds() {
    ValkeyRateLimiter limiter =
        new ValkeyRateLimiter((k, c, w) -> 1_500L, new Bucket4jRateLimiter(), true);

    assertThatThrownBy(() -> limiter.consume("ip", RULE))
        .isInstanceOfSatisfying(
            RateLimitExceededException.class, e -> assertThat(e.retryAfterSeconds()).isEqualTo(2L));
  }

  @Test
  void keyIsNamespacedByRuleCapacityAndWindowAreSent() {
    List<String> keys = new ArrayList<>();
    List<Long> sizing = new ArrayList<>();
    ValkeyRateLimiter limiter =
        new ValkeyRateLimiter(
            (key, capacity, window) -> {
              keys.add(key);
              sizing.add(capacity);
              sizing.add(window);
              return 0L;
            },
            new Bucket4jRateLimiter(),
            true);

    limiter.consume("203.0.113.9", RULE);

    assertThat(keys).containsExactly("kovil:rl:login|203.0.113.9");
    assertThat(sizing).containsExactly(1L, 60_000L);
  }

  @Test
  void valkeyErrorFallsBackToLocalBucket() {
    ValkeyRateLimiter limiter =
        new ValkeyRateLimiter(
            (k, c, w) -> {
              throw new IllegalStateException("connection refused");
            },
            new Bucket4jRateLimiter(),
            true);

    limiter.consume("ip", RULE);

    assertThatThrownBy(() -> limiter.consume("ip", RULE))
        .isInstanceOf(RateLimitExceededException.class);
  }

  @Test
  void emptyReplyFallsBackToLocalBucket() {
    ValkeyRateLimiter limiter =
        new ValkeyRateLimiter((k, c, w) -> null, new Bucket4jRateLimiter(), true);

    limiter.consume("ip", RULE);

    assertThatThrownBy(() -> limiter.consume("ip", RULE))
        .isInstanceOf(RateLimitExceededException.class);
  }

  @Test
  void retryAfterIsAtLeastOneSecond() {
    assertThat(ValkeyRateLimiter.retryAfterSeconds(1L)).isEqualTo(1L);
    assertThat(ValkeyRateLimiter.retryAfterSeconds(1_000L)).isEqualTo(1L);
    assertThat(ValkeyRateLimiter.retryAfterSeconds(1_001L)).isEqualTo(2L);
  }
}
