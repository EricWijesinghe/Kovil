package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReviewPointsRuleTest {

  private final ReviewPointsRule rule = new ReviewPointsRule(5, 1_000, 10_000);

  @Test
  void fivePercentOfPaidAmountCappedAtMax() {
    assertThat(rule.points(20_000, false, true)).isEqualTo(1_000L);
    assertThat(rule.points(12_000, false, true)).isEqualTo(600L);
  }

  @Test
  void underFloorOnlyTextReviewsEarn() {
    assertThat(rule.points(9_999, true, false)).isZero();
    assertThat(rule.points(9_999, true, true)).isEqualTo(499L);
    assertThat(rule.points(9_999, false, true)).isEqualTo(499L);
  }

  @Test
  void atOrAboveFloorPhotoReviewEarnsWithoutText() {
    assertThat(rule.points(10_000, true, false)).isEqualTo(500L);
    assertThat(rule.points(10_000, false, false)).isZero();
  }
}
