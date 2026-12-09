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
  void ratePercentIsZeroWithoutOrders() {
    assertThat(SellerPenaltyPolicy.ratePercent(4, 0)).isZero();
    assertThat(SellerPenaltyPolicy.ratePercent(0, 10)).isZero();
  }
}
