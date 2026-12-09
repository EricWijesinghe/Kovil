package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SizeConversionTest {

  @Test
  void convertsKoreanTopSizeToEveryReferenceSystem() {
    var ref = SizeConversion.lookupTop("66");
    assertThat(ref).isPresent();
    assertThat(ref.get().us()).isEqualTo("8");
    assertThat(ref.get().eu()).isEqualTo("36");
    assertThat(ref.get().uk()).isEqualTo("10");
    assertThat(ref.get().jp()).isEqualTo("9");
  }

  @Test
  void trimsInputAndReturnsEmptyForUnknownSize() {
    assertThat(SizeConversion.lookupTop(" 77 ")).isPresent();
    assertThat(SizeConversion.lookupTop("999")).isEmpty();
    assertThat(SizeConversion.lookupTop(null)).isEmpty();
  }

  @Test
  void describesEachKnownSizeAndKeepsUnknownSizesAsIs() {
    assertThat(SizeConversion.describe(java.util.List.of("66", "XL")))
        .isEqualTo("66: US 8 / EU 36 / UK 10 / JP 9, XL");
  }

  @Test
  void describeIsEmptyWithoutSizes() {
    assertThat(SizeConversion.describe(java.util.List.of())).isEmpty();
    assertThat(SizeConversion.describe(null)).isEmpty();
  }

  @Test
  void convertsCentimetresToInchesRoundedToOneDecimal() {
    assertThat(SizeConversion.cmToInches(2.54)).isEqualTo(1.0);
    assertThat(SizeConversion.cmToInches(56)).isEqualTo(22.0);
    assertThat(SizeConversion.cmToInches(58)).isEqualTo(22.8);
    assertThat(SizeConversion.cmToInches(0)).isEqualTo(0.0);
  }
}
