package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SellerQualityMetricsTest {

  @Test
  void ratePercentRoundsToOneDecimal() {
    assertThat(SellerPenaltyPolicy.ratePercent(1, 32)).isEqualTo(3.1);
    assertThat(SellerPenaltyPolicy.ratePercent(2, 3)).isEqualTo(66.7);
  }

  @Test
  void averageResponseHoursRoundsToOneDecimal() {
    assertThat(SellerPenaltyPolicy.averageResponseHours(3600.0 * 6, 1)).isEqualTo(6.0);
    assertThat(SellerPenaltyPolicy.averageResponseHours(3600.0 * 10, 3)).isEqualTo(3.3);
  }

  @Test
  void averageResponseHoursIsNullWithoutReplies() {
    assertThat(SellerPenaltyPolicy.averageResponseHours(0.0, 0)).isNull();
  }

  @Test
  void ratePercentIsZeroWithoutOrders() {
    assertThat(SellerPenaltyPolicy.ratePercent(4, 0)).isZero();
    assertThat(SellerPenaltyPolicy.ratePercent(0, 10)).isZero();
  }
}
