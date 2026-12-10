package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PromoWalletStatusTest {

  private static final Instant NOW = Instant.parse("2026-06-01T00:00:00Z");

  private static CouponRow coupon(int perUserLimit, Instant endsAt, String status) {
    return new CouponRow(
        UUID.randomUUID(),
        "Welcome",
        "PLATFORM",
        null,
        "FIXED",
        1000L,
        null,
        null,
        0L,
        NOW.minusSeconds(3600),
        endsAt,
        perUserLimit,
        null,
        0,
        status,
        "CLAIM",
        true,
        false,
        List.of());
  }

  @Test
  void spentAllowanceIsUsedEvenIfStillLive() {
    CouponRow c = coupon(1, NOW.plusSeconds(86_400), "ACTIVE");

    assertThat(PromoService.walletStatus(c, 1, NOW)).isEqualTo("USED");
  }

  @Test
  void pastEndIsExpiredWhenUnused() {
    CouponRow c = coupon(1, NOW, "ACTIVE");

    assertThat(PromoService.walletStatus(c, 0, NOW)).isEqualTo("EXPIRED");
  }

  @Test
  void liveUnusedCouponKeepsItsOwnStatus() {
    CouponRow c = coupon(2, NOW.plusSeconds(86_400), "PAUSED");

    assertThat(PromoService.walletStatus(c, 1, NOW)).isEqualTo("PAUSED");
  }
}
