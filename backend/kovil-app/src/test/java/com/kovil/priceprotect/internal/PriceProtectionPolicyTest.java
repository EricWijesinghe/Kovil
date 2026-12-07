package com.kovil.priceprotect.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class PriceProtectionPolicyTest {

  @Test
  void creditIsGapTimesQty() {
    long credit = PriceProtectionPolicy.creditFor(50_000L, 42_000L, 2, 0L);

    assertThat(credit).isEqualTo(16_000L);
  }

  @Test
  void noCreditWhenPriceDidNotDrop() {
    assertThat(PriceProtectionPolicy.creditFor(50_000L, 50_000L, 1, 0L)).isZero();
    assertThat(PriceProtectionPolicy.creditFor(50_000L, 60_000L, 1, 0L)).isZero();
  }

  @Test
  void creditCappedByRemainingMonthlyAllowance() {
    long credit = PriceProtectionPolicy.creditFor(90_000L, 10_000L, 1, 30_000L);

    assertThat(credit).isEqualTo(PriceProtectionPolicy.MONTHLY_CAP_KRW - 30_000L);
  }

  @Test
  void noCreditWhenMonthlyCapExhausted() {
    assertThat(PriceProtectionPolicy.creditFor(90_000L, 10_000L, 1, 100_000L)).isZero();
  }

  @Test
  void windowIsSevenDaysBack() {
    Instant now = Instant.parse("2026-12-07T00:00:00Z");

    assertThat(PriceProtectionPolicy.windowStart(now))
        .isEqualTo(Instant.parse("2026-11-30T00:00:00Z"));
  }

  @Test
  void monthStartUsesSeoulCalendar() {
    Instant now = Instant.parse("2026-12-01T10:00:00Z");

    assertThat(PriceProtectionPolicy.monthStart(now))
        .isEqualTo(Instant.parse("2026-11-30T15:00:00Z"));
  }
}
