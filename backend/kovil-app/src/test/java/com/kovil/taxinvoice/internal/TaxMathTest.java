package com.kovil.taxinvoice.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TaxMathTest {

  @Test
  void splitsVatInclusiveTotal() {
    assertThat(TaxMath.vat(11_000)).isEqualTo(1_000);
    assertThat(TaxMath.supply(11_000)).isEqualTo(10_000);
  }

  @Test
  void roundsHalfUpOnVat() {
    assertThat(TaxMath.vat(16)).isEqualTo(1);
    assertThat(TaxMath.supply(16)).isEqualTo(15);
    assertThat(TaxMath.vat(1)).isZero();
  }
}
