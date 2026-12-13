package com.kovil.system.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ReviewPointsRuleTest {

  private final ReviewPointsRule rule = new ReviewPointsRule(5, 1_000, 10_000, 20);

  @Test
  void fivePercentOfPaidAmountCappedAtMax() {
    assertThat(rule.points(20_000, false, 20)).isEqualTo(1_000L);
    assertThat(rule.points(12_000, false, 20)).isEqualTo(600L);
  }

  @Test
  void underFloorOnlyTextReviewsEarn() {
    assertThat(rule.points(9_999, true, 0)).isZero();
    assertThat(rule.points(9_999, true, 20)).isEqualTo(499L);
    assertThat(rule.points(9_999, false, 20)).isEqualTo(499L);
  }

  @Test
  void atOrAboveFloorPhotoReviewEarnsWithoutText() {
    assertThat(rule.points(10_000, true, 0)).isEqualTo(500L);
    assertThat(rule.points(10_000, false, 19)).isZero();
  }

  @Test
  void readsTheBenefitsSettings() {
    Map<String, Long> values =
        Map.of(
            BenefitKeys.POINTS_RATE, 3L,
            BenefitKeys.POINTS_MAX, 300L,
            BenefitKeys.POINTS_TEXT_ONLY_BELOW, 5_000L,
            BenefitKeys.POINTS_MIN_CHARS, 20L);

    ReviewPointsRule read = ReviewPointsRule.from(values::get);

    assertThat(read).isEqualTo(new ReviewPointsRule(3, 300, 5_000, 20));
    assertThat(read.points(50_000, false, 25)).isEqualTo(300L);
  }
}
