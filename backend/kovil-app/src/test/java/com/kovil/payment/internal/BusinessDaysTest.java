package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class BusinessDaysTest {

  private static final ZoneOffset UTC = ZoneOffset.UTC;

  @Test
  void sameDayIsZero() {
    assertThat(
            BusinessDays.elapsed(
                Instant.parse("2026-12-09T01:00:00Z"), Instant.parse("2026-12-09T23:00:00Z"), UTC))
        .isZero();
  }

  @Test
  void weekendsDoNotCount() {
    // Fri 2026-12-04 to Mon 2026-12-07: only Monday counts.
    assertThat(
            BusinessDays.elapsed(
                Instant.parse("2026-12-04T01:00:00Z"), Instant.parse("2026-12-07T01:00:00Z"), UTC))
        .isEqualTo(1);
  }

  @Test
  void tenBusinessDaysAcrossTwoWeeks() {
    assertThat(
            BusinessDays.elapsed(
                Instant.parse("2026-11-23T01:00:00Z"), Instant.parse("2026-12-07T01:00:00Z"), UTC))
        .isEqualTo(10);
  }
}
