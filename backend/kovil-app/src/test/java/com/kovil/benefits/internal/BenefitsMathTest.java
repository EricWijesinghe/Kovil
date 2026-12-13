package com.kovil.benefits.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BenefitsMathTest {

  @Test
  void translationCostIsPricePerThousandCharsRoundedDown() {
    assertThat(BenefitsMath.translationCostKrw(2_500L, 40L)).isEqualTo(100L);
    assertThat(BenefitsMath.translationCostKrw(999L, 1_000L)).isEqualTo(999L);
  }

  @Test
  void unconfiguredPriceMeansNoCost() {
    assertThat(BenefitsMath.translationCostKrw(1_000_000L, 0L)).isZero();
  }

  @Test
  void commissionIsTheNegatedCreditSum() {
    assertThat(BenefitsMath.commissionFromLedger(-300L)).isEqualTo(300L);
  }
}
