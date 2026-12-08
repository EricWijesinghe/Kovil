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
  void percentCouponRoundsDownWithoutCap() {
    CouponRow coupon = platform("PERCENT", null, 15, null, 0L);
    List<Line> lines = List.of(new Line(SELLER_A, 1_001L));

    Map<UUID, Long> out = DiscountCalculator.discounts(List.of(coupon), lines);

    assertThat(out.get(coupon.id())).isEqualTo(150L);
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

  @Test
  void targetedSellerCouponCountsOnlyItsProducts() {
    UUID targeted = UUID.randomUUID();
    CouponRow coupon = withTargets(seller(SELLER_A, "FIXED", 5_000L, null), List.of(targeted));
    List<Line> lines =
        List.of(
            new Line(SELLER_A, targeted, 10_000L), new Line(SELLER_A, UUID.randomUUID(), 40_000L));

    Map<UUID, Long> out = DiscountCalculator.discounts(List.of(coupon), lines);

    assertThat(out).containsEntry(coupon.id(), 5_000L);
  }

  @Test
  void targetedCouponRejectsWhenNoTargetedLineInCart() {
    CouponRow coupon =
        withTargets(seller(SELLER_A, "FIXED", 5_000L, null), List.of(UUID.randomUUID()));
    List<Line> lines = List.of(new Line(SELLER_A, UUID.randomUUID(), 40_000L));

    assertThatThrownBy(() -> DiscountCalculator.discounts(List.of(coupon), lines))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.COUPON_NOT_APPLICABLE);
  }

  @Test
  void sellerCouponPercentIsCappedAndIgnoresOtherSellersLines() {
    CouponRow coupon = seller(SELLER_A, "PERCENT", null, 70);
    CouponRow capped = withCap(coupon, 3_000L);
    List<Line> lines = List.of(new Line(SELLER_A, 10_000L), new Line(SELLER_B, 90_000L));

    Map<UUID, Long> out = DiscountCalculator.discounts(List.of(capped), lines);

    assertThat(out.get(capped.id())).isEqualTo(3_000L);
  }

  private static CouponRow withTargets(CouponRow c, List<UUID> targets) {
    return new CouponRow(
        c.id(),
        c.name(),
        c.funding(),
        c.sellerUserId(),
        c.kind(),
        c.valueKrw(),
        c.percent(),
        c.capKrw(),
        c.minSpendKrw(),
        c.startsAt(),
        c.endsAt(),
        c.perUserLimit(),
        c.totalQuota(),
        c.redeemedCount(),
        c.status(),
        c.issuanceMode(),
        c.issuanceOpen(),
        c.needsReview(),
        targets);
  }

  private static CouponRow withCap(CouponRow c, long cap) {
    return new CouponRow(
        c.id(),
        c.name(),
        c.funding(),
        c.sellerUserId(),
        c.kind(),
        c.valueKrw(),
        c.percent(),
        cap,
        c.minSpendKrw(),
        c.startsAt(),
        c.endsAt(),
        c.perUserLimit(),
        c.totalQuota(),
        c.redeemedCount(),
        c.status(),
        c.issuanceMode(),
        c.issuanceOpen(),
        c.needsReview(),
        c.targetProductIds());
  }

  private static CouponRow platform(
      String kind, Long value, Integer percent, Long cap, long minSpend) {
    return row("PLATFORM", null, kind, value, percent, cap, minSpend);
  }

  private static CouponRow seller(long sellerId, String kind, Long value, Integer percent) {
    return row("SELLER", sellerId, kind, value, percent, null, 0L);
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
        "CLAIM",
        true,
        false,
        List.of());
  }
}
