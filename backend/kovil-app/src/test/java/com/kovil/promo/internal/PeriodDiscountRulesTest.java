package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PeriodDiscountRulesTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final Instant LATER = NOW.plusSeconds(3600);

  @Test
  void discountedPriceRoundsTheDiscountDownAndSharesCouponMath() {
    // Arrange / Act / Assert: 30 percent of 10,000 KRW is 3,000 off; 33 percent of 1,001 rounds
    // down
    assertThat(PeriodDiscountRules.discountedPrice(10_000, 30)).isEqualTo(7_000);
    assertThat(PeriodDiscountRules.discountedPrice(1_001, 33)).isEqualTo(671);
    assertThat(DiscountCalculator.percentOff(10_000, 30)).isEqualTo(3_000);
  }

  @Test
  void discountedPriceNeverDropsBelowOneWon() {
    assertThat(PeriodDiscountRules.discountedPrice(1, 90)).isEqualTo(1);
    assertThat(PeriodDiscountRules.discountedPrice(2, 90)).isEqualTo(1);
  }

  @Test
  void validateAcceptsTheBoundaryPercents() {
    PeriodDiscountRules.validate(1, LATER, LATER.plusSeconds(60), NOW);
    PeriodDiscountRules.validate(90, LATER, LATER.plusSeconds(60), NOW);
  }

  @Test
  void validateRejectsPercentOutsideOneToNinety() {
    assertThatThrownBy(() -> PeriodDiscountRules.validate(0, LATER, LATER.plusSeconds(60), NOW))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("percent");
    assertThatThrownBy(() -> PeriodDiscountRules.validate(91, LATER, LATER.plusSeconds(60), NOW))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void validateRejectsEndNotAfterStart() {
    assertThatThrownBy(() -> PeriodDiscountRules.validate(10, LATER, LATER, NOW))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("endsAt must be after startsAt");
  }

  @Test
  void validateRejectsWindowAlreadyOver() {
    assertThatThrownBy(() -> PeriodDiscountRules.validate(10, NOW.minusSeconds(120), NOW, NOW))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("in the future");
  }

  @Test
  void dueChecksClassifyStartAndEndBoundaries() {
    PeriodDiscount discount =
        new PeriodDiscount(
            UUID.randomUUID(),
            UUID.randomUUID(),
            1L,
            10,
            1_000,
            null,
            NOW,
            LATER,
            PeriodDiscount.SCHEDULED);
    assertThat(PeriodDiscountRules.startsBy(discount, NOW)).isTrue();
    assertThat(PeriodDiscountRules.endsBy(discount, NOW)).isFalse();
    assertThat(PeriodDiscountRules.endsBy(discount, LATER)).isTrue();
  }

  @Test
  void overlapErrorCodeIsDistinct() {
    assertThat(ErrorCode.PERIOD_DISCOUNT_OVERLAP).isNotEqualTo(ErrorCode.COUPON_INVALID);
  }
}
