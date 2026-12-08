package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CouponRowTest {

  private static final Instant NOW = Instant.parse("2026-12-10T00:00:00Z");

  @Test
  void stoppedSellerCouponStopsNewIssuanceButStillRedeems() {
    CouponRow stopped = row("STOPPED");

    assertThat(stopped.issuable(NOW)).isFalse();
    assertThat(stopped.redeemable(NOW)).isTrue();
  }

  @Test
  void pausedCouponBlocksBothIssuanceAndRedemption() {
    CouponRow paused = row("PAUSED");

    assertThat(paused.issuable(NOW)).isFalse();
    assertThat(paused.redeemable(NOW)).isFalse();
  }

  @Test
  void expiredCouponBlocksRedemptionAfterEndsAt() {
    CouponRow active = row("ACTIVE");

    assertThat(active.redeemable(NOW.plusSeconds(3_600 * 24 * 30))).isFalse();
    assertThat(active.issuable(NOW)).isTrue();
  }

  private static CouponRow row(String status) {
    return new CouponRow(
        UUID.randomUUID(),
        "c",
        "SELLER",
        7L,
        "PERCENT",
        null,
        10,
        5_000L,
        0L,
        NOW.minusSeconds(60),
        NOW.plusSeconds(3_600 * 24 * 7),
        1,
        null,
        0,
        status,
        "CODE");
  }
}
