package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoyaltyPolicyTest {

  @Test
  void checkinDayFollowsKoreaTimeNotUtc() {
    // 15:00 UTC is 00:00 KST the next day.
    assertThat(LoyaltyPolicy.checkinDateKey(Instant.parse("2026-12-06T15:00:00Z")))
        .isEqualTo("2026-12-07");
    assertThat(LoyaltyPolicy.checkinDateKey(Instant.parse("2026-12-06T14:59:59Z")))
        .isEqualTo("2026-12-06");
  }

  @Test
  void checkoutCapIsHalfTheOrderTotal() {
    assertThat(LoyaltyPolicy.maxSpendFor(10_000)).isEqualTo(5_000L);
    assertThat(LoyaltyPolicy.maxSpendFor(1)).isZero();
  }

  @Test
  void expiryAddsTheConfiguredMonthsOutOfUtc() {
    assertThat(LoyaltyLedger.expiry(Instant.parse("2026-01-31T00:00:00Z"), 12))
        .isEqualTo(Instant.parse("2027-01-31T00:00:00Z"));
  }
}
