package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.PayoutPolicy.holdElapsed;
import static com.kovil.settlement.internal.PayoutPolicy.monthStart;
import static com.kovil.settlement.internal.PayoutPolicy.remainingCap;
import static com.kovil.settlement.internal.PayoutPolicy.requiresStepUp;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PayoutPolicyTest {

  @Test
  void stepUpIsRequiredOnlyAboveFiveMillion() {
    assertThat(requiresStepUp(5_000_000L)).isFalse();
    assertThat(requiresStepUp(5_000_001L)).isTrue();
  }

  @Test
  void interimCapAppliesUntilFullyApproved() {
    assertThat(remainingCap("APPROVAL_REQUIRED", 400_000L)).isEqualTo(600_000L);
    assertThat(remainingCap("PARTIALLY_APPROVED", 1_000_000L)).isZero();
    assertThat(remainingCap("APPROVED", 9_999_999_999L)).isEqualTo(Long.MAX_VALUE);
  }

  @Test
  void newAccountHoldIsTwentyFourHours() {
    Instant setAt = Instant.parse("2026-12-01T00:00:00Z");

    assertThat(holdElapsed(setAt, setAt.plus(Duration.ofHours(23)))).isFalse();
    assertThat(holdElapsed(setAt, setAt.plus(Duration.ofHours(24)))).isTrue();
  }

  @Test
  void monthBoundaryFollowsSeoulCalendar() {
    // 2026-03-01 01:30 KST is still March in Seoul even though it is February in UTC.
    assertThat(monthStart(Instant.parse("2026-02-28T16:30:00Z")))
        .isEqualTo(Instant.parse("2026-02-28T15:00:00Z"));
    // 2026-02-28 23:59 KST is still February.
    assertThat(monthStart(Instant.parse("2026-02-28T14:59:00Z")))
        .isEqualTo(Instant.parse("2026-01-31T15:00:00Z"));
  }
}
