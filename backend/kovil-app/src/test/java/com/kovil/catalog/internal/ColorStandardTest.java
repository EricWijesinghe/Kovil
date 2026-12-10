package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ColorStandardTest {

  @Test
  void mapsFreeNameByEnglishOrKoreanNameIgnoringCaseAndSpaces() {
    assertThat(ColorStandard.matchFreeName("  Navy ")).contains(ColorStandard.NAVY);
    assertThat(ColorStandard.matchFreeName("네이비")).contains(ColorStandard.NAVY);
    assertThat(ColorStandard.matchFreeName("navy")).contains(ColorStandard.NAVY);
  }

  @Test
  void looksUpStandardColourByExactCodeOnly() {
    assertThat(ColorStandard.fromCode("ivory")).contains(ColorStandard.IVORY);
    assertThat(ColorStandard.fromCode("Ivory")).isEmpty();
    assertThat(ColorStandard.fromCode("크림")).isEmpty();
  }

  @Test
  void unknownOrBlankNameHasNoStandardCode() {
    assertThat(ColorStandard.matchFreeName("sunset orange")).isEmpty();
    assertThat(ColorStandard.matchFreeName("   ")).isEmpty();
    assertThat(ColorStandard.matchFreeName(null)).isEmpty();
  }

  @Test
  void codeOfReturnsStandardCodeOrNull() {
    assertThat(ColorStandard.codeOf("네이비")).isEqualTo("navy");
    assertThat(ColorStandard.codeOf("sunset orange")).isNull();
  }
}
