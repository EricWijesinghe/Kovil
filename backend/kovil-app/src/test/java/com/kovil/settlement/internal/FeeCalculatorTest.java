package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class FeeCalculatorTest {

  private static final FeePolicy DEFAULT_POLICY = new FeePolicy(UUID.randomUUID(), 400, 150);

  @Test
  void splitsGrossIntoCommissionPgFeeAndPayable() {
    FeeSplit split = FeeCalculator.split(10_000L, DEFAULT_POLICY);

    assertThat(split).isEqualTo(new FeeSplit(10_000L, 400L, 150L, 9_450L));
    assertThat(split.feeKrw()).isEqualTo(550L);
  }

  @Test
  void roundsDownInKrw() {
    FeeSplit split = FeeCalculator.split(99L, DEFAULT_POLICY);

    assertThat(split).isEqualTo(new FeeSplit(99L, 3L, 1L, 95L));
  }

  @Test
  void zeroGrossYieldsZeroSplit() {
    assertThat(FeeCalculator.split(0L, DEFAULT_POLICY)).isEqualTo(new FeeSplit(0L, 0L, 0L, 0L));
  }

  @Test
  void negativeGrossIsRejected() {
    assertThatThrownBy(() -> FeeCalculator.split(-1L, DEFAULT_POLICY))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
