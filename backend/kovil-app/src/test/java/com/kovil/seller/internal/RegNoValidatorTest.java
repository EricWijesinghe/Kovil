package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegNoValidatorTest {

  @Test
  void acceptsValidCheckDigit() {
    assertThat(RegNoValidator.isValid("1248100998")).isTrue();
  }

  @Test
  void rejectsWrongCheckDigit() {
    assertThat(RegNoValidator.isValid("1248100999")).isFalse();
  }

  @Test
  void rejectsWrongLengthOrNonDigits() {
    assertThat(RegNoValidator.isValid("124810099")).isFalse();
    assertThat(RegNoValidator.isValid("12481009988")).isFalse();
    assertThat(RegNoValidator.isValid("124-81-00998")).isFalse();
    assertThat(RegNoValidator.isValid(null)).isFalse();
  }
}
