package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class QuietHoursPolicyTest {

  @Test
  void blocksFrom2100ThroughMorningAndAllowsDaytime() {
    // 2026-12-07 12:00 KST is 03:00 UTC
    assertThat(QuietHoursPolicy.nextAllowed(Instant.parse("2026-12-07T03:00:00Z"))).isEmpty();
    // 21:30 KST and 07:59 KST are both quiet
    assertThat(QuietHoursPolicy.nextAllowed(Instant.parse("2026-12-07T12:30:00Z")))
        .contains(Instant.parse("2026-12-07T23:00:00Z"));
    assertThat(QuietHoursPolicy.nextAllowed(Instant.parse("2026-12-06T22:59:00Z")))
        .contains(Instant.parse("2026-12-06T23:00:00Z"));
  }

  @Test
  void resumesAtEightAmKstAfterMidnight() {
    // 01:00 KST on 12-08 resumes 08:00 KST on 12-08 (= 12-07T23:00Z)
    Optional<Instant> resume = QuietHoursPolicy.nextAllowed(Instant.parse("2026-12-07T16:00:00Z"));
    assertThat(resume).contains(Instant.parse("2026-12-07T23:00:00Z"));
  }

  @Test
  void eightAmExactlyIsAllowed() {
    assertThat(QuietHoursPolicy.nextAllowed(Instant.parse("2026-12-07T23:00:00Z"))).isEmpty();
  }
}
