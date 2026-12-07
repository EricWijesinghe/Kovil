package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** RFC 6238 appendix B vectors (SHA-1, shared secret "12345678901234567890"), 6-digit form. */
class TotpVerifierTest {

  private static final byte[] KEY = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);

  @Test
  void matchesRfcVectorAtT59() {
    assertThat(TotpVerifier.code(KEY, 1L)).isEqualTo("287082");
  }

  @Test
  void matchesRfcVectorAtLargeCounter() {
    assertThat(TotpVerifier.code(KEY, 37_037_036L)).isEqualTo("081804");
  }

  @Test
  void acceptsPreviousStepForClockDrift() {
    // At t=60 the current step is 2; the code from step 1 (t=59) is inside the one-step window.
    assertThat(TotpVerifier.matchingStep(KEY, "287082", Instant.ofEpochSecond(60))).isEqualTo(1L);
  }

  @Test
  void rejectsCodeOutsideWindow() {
    assertThat(TotpVerifier.matchingStep(KEY, "287082", Instant.ofEpochSecond(59 + 30 * 5)))
        .isEqualTo(-1L);
  }

  @Test
  void rejectsWrongCode() {
    assertThat(TotpVerifier.matchingStep(KEY, "000000", Instant.ofEpochSecond(59))).isEqualTo(-1L);
  }
}
