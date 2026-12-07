package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.ratelimit.RateLimitExceededException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class OtpSendBackoffTest {

  private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  void waitDoublesPerSendAndCapsAtOneHour() {
    assertThat(OtpSendBackoff.waitAfter(1)).isEqualTo(Duration.ofSeconds(30));
    assertThat(OtpSendBackoff.waitAfter(2)).isEqualTo(Duration.ofSeconds(60));
    assertThat(OtpSendBackoff.waitAfter(3)).isEqualTo(Duration.ofSeconds(120));
    assertThat(OtpSendBackoff.waitAfter(20)).isEqualTo(OtpSendBackoff.MAX);
  }

  @Test
  void firstSendIsAlwaysAllowed() {
    OtpSendBackoff backoff = new OtpSendBackoff();

    backoff.checkAndRecord("bidx", T0);
  }

  @Test
  void rejectsWithCeilingSecondsUntilAllowed() {
    OtpSendBackoff backoff = new OtpSendBackoff();
    backoff.checkAndRecord("bidx", T0);

    assertThatThrownBy(() -> backoff.checkAndRecord("bidx", T0.plusMillis(1_500)))
        .isInstanceOf(RateLimitExceededException.class)
        .satisfies(
            e -> assertThat(((RateLimitExceededException) e).retryAfterSeconds()).isEqualTo(29L));
  }

  @Test
  void destinationsAreIndependent() {
    OtpSendBackoff backoff = new OtpSendBackoff();
    backoff.checkAndRecord("a", T0);

    backoff.checkAndRecord("b", T0);
  }

  @Test
  void rejectedSendDoesNotAdvanceState() {
    OtpSendBackoff backoff = new OtpSendBackoff();
    backoff.checkAndRecord("bidx", T0);
    assertThatThrownBy(() -> backoff.checkAndRecord("bidx", T0.plusSeconds(1)))
        .isInstanceOf(RateLimitExceededException.class);

    backoff.checkAndRecord("bidx", T0.plusSeconds(30));
  }
}
