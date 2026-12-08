package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.promo.api.PromoApi.Best;
import com.kovil.promo.api.PromoApi.Line;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CouponPickerTest {

  private static final long SELLER_A = 10L;
  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

  @Test
  void picksLargestPlatformAndSellerPair() {
    CouponRow platformFixed = row("PLATFORM", null, "FIXED", 3_000L, null, null, 0L);
    CouponRow platformPercent = row("PLATFORM", null, "PERCENT", null, 20, 20_000L, 0L);
    CouponRow sellerFixed = row("SELLER", SELLER_A, "FIXED", 5_000L, null, null, 0L);
    List<Line> lines = List.of(new Line(SELLER_A, 100_000L));

    Best best = CouponPicker.best(List.of(platformFixed, platformPercent, sellerFixed), lines);

    assertThat(best.couponIds()).containsExactly(platformPercent.id(), sellerFixed.id());
    assertThat(best.discountKrw()).isEqualTo(25_000L);
  }

  @Test
  void skipsCouponWhoseMinimumSpendIsNotMet() {
    CouponRow big = row("SELLER", SELLER_A, "FIXED", 9_000L, null, null, 200_000L);
    CouponRow small = row("SELLER", SELLER_A, "FIXED", 1_000L, null, null, 0L);
    List<Line> lines = List.of(new Line(SELLER_A, 50_000L));

    Best best = CouponPicker.best(List.of(big, small), lines);

    assertThat(best.couponIds()).containsExactly(small.id());
    assertThat(best.discountKrw()).isEqualTo(1_000L);
  }

  @Test
  void returnsEmptyWhenNothingApplies() {
    Best best = CouponPicker.best(List.of(), List.of(new Line(SELLER_A, 50_000L)));

    assertThat(best.couponIds()).isEmpty();
    assertThat(best.discountKrw()).isZero();
  }

  private static CouponRow row(
      String funding, Long seller, String kind, Long value, Integer percent, Long cap, long min) {
    return new CouponRow(
        UUID.randomUUID(),
        "c",
        funding,
        seller,
        kind,
        value,
        percent,
        cap,
        min,
        NOW.minusSeconds(60),
        NOW.plusSeconds(3_600),
        1,
        null,
        0,
        "ACTIVE",
        "CLAIM",
        true,
        false,
        List.of());
  }
}
