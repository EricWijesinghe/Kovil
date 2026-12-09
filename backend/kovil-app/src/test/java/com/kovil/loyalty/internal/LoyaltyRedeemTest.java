package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class LoyaltyRedeemTest {

  private static final LoyaltyPointsProperties DEFAULTS =
      new LoyaltyPointsProperties(false, null, null, null, null, null, null, null, null);
  private final LoyaltyService loyalty = new LoyaltyService(null, null, null, null, DEFAULTS, null);

  @Test
  void rejectsRedemptionBelowTheMinimum() {
    assertThatThrownBy(() -> loyalty.requireRedeemable(999L, 10_000L))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void acceptsTheMinimumWhenItIsWithinTheCap() {
    assertThatCode(() -> loyalty.requireRedeemable(1_000L, 10_000L)).doesNotThrowAnyException();
  }

  @Test
  void rejectsRedemptionAboveHalfTheOrderTotal() {
    assertThatThrownBy(() -> loyalty.requireRedeemable(1_600L, 3_000L))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void acceptsRedemptionExactlyAtHalfTheOrderTotal() {
    assertThatCode(() -> loyalty.requireRedeemable(1_500L, 3_000L)).doesNotThrowAnyException();
  }
}
