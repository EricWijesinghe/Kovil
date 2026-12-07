package com.kovil.shared.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class Bucket4jRateLimiterTest {

  private final Bucket4jRateLimiter limiter = new Bucket4jRateLimiter();
  private final RateRule rule = new RateRule("test.rule", 2, Duration.ofMinutes(1));

  @Test
  void rejectsOnceBucketIsEmpty() {
    limiter.consume("ip-1", rule);
    limiter.consume("ip-1", rule);

    assertThatThrownBy(() -> limiter.consume("ip-1", rule))
        .isInstanceOf(RateLimitExceededException.class)
        .satisfies(
            e -> assertThat(((RateLimitExceededException) e).retryAfterSeconds()).isPositive());
  }

  @Test
  void keysHaveIndependentBuckets() {
    limiter.consume("ip-1", rule);
    limiter.consume("ip-1", rule);

    assertThatCode(() -> limiter.consume("ip-2", rule)).doesNotThrowAnyException();
  }

  @Test
  void ruleNameSeparatesBucketsForSameKey() {
    limiter.consume("ip-1", rule);
    limiter.consume("ip-1", rule);

    assertThatCode(() -> limiter.consume("ip-1", new RateRule("other", 2, Duration.ofMinutes(1))))
        .doesNotThrowAnyException();
  }

  @Test
  void invalidRuleIsRejected() {
    assertThatThrownBy(() -> new RateRule("", 1, Duration.ofSeconds(1)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new RateRule("r", 0, Duration.ofSeconds(1)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new RateRule("r", 1, Duration.ZERO))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
