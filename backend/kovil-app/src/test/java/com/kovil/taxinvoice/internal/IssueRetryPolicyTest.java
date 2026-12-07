package com.kovil.taxinvoice.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class IssueRetryPolicyTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

  @Test
  void backsOffExponentially() {
    assertThat(IssueRetryPolicy.nextAttempt(NOW, 1)).isEqualTo(NOW.plus(Duration.ofMinutes(2)));
    assertThat(IssueRetryPolicy.nextAttempt(NOW, 4)).isEqualTo(NOW.plus(Duration.ofMinutes(16)));
  }

  @Test
  void marksExhaustedAtMaxAttempts() {
    assertThat(IssueRetryPolicy.exhausted(IssueRetryPolicy.MAX_ATTEMPTS - 1)).isFalse();
    assertThat(IssueRetryPolicy.exhausted(IssueRetryPolicy.MAX_ATTEMPTS)).isTrue();
  }
}
