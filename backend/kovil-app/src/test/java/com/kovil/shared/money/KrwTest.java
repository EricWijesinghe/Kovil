package com.kovil.shared.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class KrwTest {

  @Test
  void addsAndSubtractsWholeWon() {
    Krw price = new Krw(3_000L);

    assertThat(price.plus(new Krw(1_000L))).isEqualTo(new Krw(4_000L));
    assertThat(price.minus(new Krw(5_000L))).isEqualTo(new Krw(-2_000L));
  }

  @Test
  void multipliesByQuantity() {
    assertThat(new Krw(1_500L).times(4)).isEqualTo(new Krw(6_000L));
  }

  @Test
  void zeroIsIdentityForPlus() {
    assertThat(Krw.ZERO.plus(new Krw(700L))).isEqualTo(new Krw(700L));
  }

  @Test
  void overflowThrowsInsteadOfWrapping() {
    Krw max = new Krw(Long.MAX_VALUE);

    assertThatThrownBy(() -> max.plus(new Krw(1L))).isInstanceOf(ArithmeticException.class);
    assertThatThrownBy(() -> max.times(2)).isInstanceOf(ArithmeticException.class);
  }
}
