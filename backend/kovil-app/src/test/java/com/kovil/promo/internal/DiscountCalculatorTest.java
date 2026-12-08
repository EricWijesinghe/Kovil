package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.promo.api.PromoApi.Line;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DiscountCalculatorTest {

  private static final long SELLER_A = 10L;
  private static final long SELLER_B = 20L;
  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

  @Test
  void fixedCouponTakesValueWhenSpendCoversIt() {
    CouponRow coupon = platform("FIXED", 5_000L, null, null, 0L);
    List<Line> lines = List.of(new Line(SELLER_A, 30_000L));

    Map<UUID, Long> out = DiscountCalculator.discounts(List.of(coupon), lines);

    assertThat(out).containsEntry(coupon.id(), 5_000L);
  }

  @Test
  void percentCouponIsCappedAtCap() {
    CouponRow coupon = platform("PERCENT", null, 20, 8_000L, 0L);
    List<Line> lines = List.of(new Line(SELLER_A, 100_000L));

    Map<UUID, Long> out = DiscountCalculator.discounts(List.of(coupon), lines);

    assertThat(out.get(coupon.id())).isEqualTo(8_000L);
  }

  @Test
  void percentCouponRoundsDownBelowCap() {
    CouponRow coupon = platform("PERCENT", null, 15, 5_000L, 0L);
    List<Line> lines = List.of(new Line(SELLER_A, 1_001L));

    Map<UUID, Long> out = DiscountCalculator.discounts(List.of(coupon), lines);

    assertThat(out.get(coupon.id())).isEqualTo(150L);
  }

  @Test
  void sellerPercentCouponCapsOnlySellerLines() {
    CouponRow coupon = seller(SELLER_A, "PERCENT", null, 50);
    List<Line> lines = List.of(new Line(SELLER_A, 40_000L), new Line(SELLER_B, 90_000L));

    Map<UUID, Long> out = DiscountCalculator.discounts(List.of(coupon), lines);

    assertThat(out.get(coupon.id())).isEqualTo(10_000L);
    assertThat(DiscountCalculator.eligibleSubtotal(coupon, lines)).isEqualTo(40_000L);
  }

  @Test
  void minSpendNotMetIsRejected() {
    CouponRow coupon = platform("FIXED", 5_000L, null, null, 50_000L);
    List<Line> lines = List.of(new Line(SELLER_A, 49_999L));

    assertThatThrownBy(() -> DiscountCalculator.discounts(List.of(coupon), lines))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.COUPON_NOT_APPLICABLE);
  }

  @Test
  void sellerCouponOnlyCountsThatSellersLines() {
    CouponRow coupon = seller(SELLER_A, "FIXED", 3_000L, null);
    List<Line> lines = List.of(new Line(SELLER_A, 10_000L), new Line(SELLER_B, 90_000L));
    List<Line> onlyOther = List.of(new Line(SELLER_B, 90_000L));

    assertThat(DiscountCalculator.discounts(List.of(coupon), lines).get(coupon.id()))
        .isEqualTo(3_000L);
    assertThatThrownBy(() -> DiscountCalculator.discounts(List.of(coupon), onlyOther))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void stackedDiscountsNeverExceedItemsTotal() {
    CouponRow platform = platform("FIXED", 8_000L, null, null, 0L);
    CouponRow seller = seller(SELLER_A, "FIXED", 8_000L, null);
    List<Line> lines = List.of(new Line(SELLER_A, 10_000L));

    Map<UUID, Long> out = DiscountCalculator.discounts(List.of(seller, platform), lines);

    assertThat(out.values()).containsExactly(8_000L, 2_000L);
  }

  private static CouponRow platform(
      String kind, Long value, Integer percent, Long cap, long minSpend) {
    return row("PLATFORM", null, kind, value, percent, cap, minSpend);
  }

  private static CouponRow seller(long sellerId, String kind, Long value, Integer percent) {
    return row("SELLER", sellerId, kind, value, percent, percent == null ? null : 10_000L, 0L);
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
        NOW.plusSeconds(60),
        1,
        null,
        0,
        "ACTIVE",
        "CODE");
  }
}
