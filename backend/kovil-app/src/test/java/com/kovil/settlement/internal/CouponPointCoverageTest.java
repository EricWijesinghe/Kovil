package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CouponPointCoverageTest {

  @Test
  void sharesAreProportionalAndSumToRemainder() {
    long[] shares = CouponPointCoverage.shares(1_000, List.of(6_000L, 3_000L, 3_000L));

    assertThat(shares).containsExactly(500, 250, 250);
    assertThat(shares[0] + shares[1] + shares[2]).isEqualTo(1_000);
  }

  @Test
  void negativeRemainderStaysExact() {
    long[] shares = CouponPointCoverage.shares(-10, List.of(1L, 2L));

    assertThat(shares[0] + shares[1]).isEqualTo(-10);
  }

  @Test
  void zeroGrossGivesWholeRemainderToLastLine() {
    assertThat(CouponPointCoverage.shares(5, List.of(0L, 0L))).containsExactly(0, 5);
  }
}
