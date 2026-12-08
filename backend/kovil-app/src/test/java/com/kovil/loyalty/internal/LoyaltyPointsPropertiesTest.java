package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class LoyaltyPointsPropertiesTest {

  @Test
  void defaultsMatchTheSpecTable() {
    LoyaltyPointsProperties p =
        new LoyaltyPointsProperties(false, null, null, null, null, null, null, null, null);

    assertThat(p.minUsePoints()).isEqualTo(1_000L);
    assertThat(p.reviewTextPoints()).isEqualTo(100L);
    assertThat(p.reviewPhotoPoints()).isEqualTo(500L);
    assertThat(p.ootdPoints()).isEqualTo(1_000L);
    assertThat(p.commentPoints()).isEqualTo(10L);
    assertThat(p.commentDailyMax()).isEqualTo(10);
    assertThat(p.reclaimWindowDays()).isEqualTo(30);
    assertThat(p.purchaseAccrualEnabled()).isFalse();
  }

  @Test
  void minimumUseCannotBeConfiguredBelowOneThousandPoints() {
    assertThatThrownBy(
            () ->
                new LoyaltyPointsProperties(false, 999L, null, null, null, null, null, null, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("min-use-points");
  }

  @Test
  void minimumUseMayBeRaisedAboveTheFloor() {
    LoyaltyPointsProperties p =
        new LoyaltyPointsProperties(false, 5_000L, null, null, null, null, null, null, null);

    assertThat(p.minUsePoints()).isEqualTo(5_000L);
  }
}
