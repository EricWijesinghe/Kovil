package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class PointsPolicyTest {

  static final PointsPolicy DEFAULTS =
      new PointsPolicy(1_000L, 100L, 500L, 20, 1_000L, 10L, 10, 30, 12);

  @Test
  void rejectsMinimumUseBelowTheOneThousandFloor() {
    assertThatThrownBy(() -> new PointsPolicy(999L, 100L, 500L, 20, 1_000L, 10L, 10, 30, 12))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("at least 1000");
  }

  @Test
  void rejectsNegativeAmountsAndLimits() {
    assertThatThrownBy(() -> new PointsPolicy(1_000L, -1L, 500L, 20, 1_000L, 10L, 10, 30, 12))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> new PointsPolicy(1_000L, 100L, 500L, 20, 1_000L, 10L, -1, 30, 12))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void validityMustBeBetweenOneAndThirtySixMonths() {
    assertThatThrownBy(() -> new PointsPolicy(1_000L, 100L, 500L, 20, 1_000L, 10L, 10, 30, 0))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("validity");
    assertThatThrownBy(() -> new PointsPolicy(1_000L, 100L, 500L, 20, 1_000L, 10L, 10, 30, 37))
        .isInstanceOf(ApiException.class);
  }
}
