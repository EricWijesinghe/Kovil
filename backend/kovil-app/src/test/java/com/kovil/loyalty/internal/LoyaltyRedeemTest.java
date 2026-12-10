package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class LoyaltyRedeemTest {

  private final PointsPolicyStore policy = mock(PointsPolicyStore.class);
  private final LoyaltyService loyalty = new LoyaltyService(null, null, null, null, policy, null);

  LoyaltyRedeemTest() {
    when(policy.current()).thenReturn(PointsPolicyTest.DEFAULTS);
  }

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
