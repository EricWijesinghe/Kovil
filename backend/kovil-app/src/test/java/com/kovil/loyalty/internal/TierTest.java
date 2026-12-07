package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TierTest {

  @Test
  void spendThresholdsPickTheHighestReachedTier() {
    assertThat(Tier.forSpend(0)).isEqualTo(Tier.BRONZE);
    assertThat(Tier.forSpend(499_999)).isEqualTo(Tier.BRONZE);
    assertThat(Tier.forSpend(500_000)).isEqualTo(Tier.SILVER);
    assertThat(Tier.forSpend(1_999_999)).isEqualTo(Tier.SILVER);
    assertThat(Tier.forSpend(2_000_000)).isEqualTo(Tier.GOLD);
  }

  @Test
  void earnRoundsDownToWholePoints() {
    assertThat(Tier.BRONZE.earnFor(12_345)).isEqualTo(123L);
    assertThat(Tier.SILVER.earnFor(10_000)).isEqualTo(150L);
    assertThat(Tier.GOLD.earnFor(999)).isEqualTo(19L);
  }
}
