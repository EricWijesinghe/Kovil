package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShippingFeePolicyTest {

  @Test
  void groupBaseIsTheHighestLineFeeWithStoreFeeForDefaults() {
    assertThat(ShippingFeePolicy.groupBaseFee(3_000L, List.of())).isEqualTo(3_000L);
    assertThat(ShippingFeePolicy.groupBaseFee(3_000L, Arrays.asList(null, null))).isEqualTo(3_000L);
    assertThat(ShippingFeePolicy.groupBaseFee(3_000L, Arrays.asList(0L, null))).isEqualTo(3_000L);
    assertThat(ShippingFeePolicy.groupBaseFee(3_000L, List.of(0L, 0L))).isZero();
    assertThat(ShippingFeePolicy.groupBaseFee(3_000L, Arrays.asList(6_000L, null)))
        .isEqualTo(6_000L);
  }
}
