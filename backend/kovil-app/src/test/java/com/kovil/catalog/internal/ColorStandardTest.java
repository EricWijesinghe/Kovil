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
  void unknownOrBlankNameHasNoStandardCode() {
    assertThat(ColorStandard.matchFreeName("sunset orange")).isEmpty();
    assertThat(ColorStandard.matchFreeName("   ")).isEmpty();
    assertThat(ColorStandard.matchFreeName(null)).isEmpty();
  }

  @Test
  void explicitLinkResolvesUnmatchedFreeNameToStandardColour() {
    assertThat(ColorStandard.resolve("크림", "ivory")).contains(ColorStandard.IVORY);
    assertThat(ColorStandard.resolve("sunset orange", "orange")).isEmpty();
  }

  @Test
  void blankLinkFallsBackToFreeNameMatch() {
    assertThat(ColorStandard.resolve("navy", null)).contains(ColorStandard.NAVY);
    assertThat(ColorStandard.resolve("navy", " ")).contains(ColorStandard.NAVY);
    assertThat(ColorStandard.resolve("크림", null)).isEmpty();
  }

  @Test
  void optionsListEveryStandardColourWithBothNames() {
    assertThat(ColorStandard.options())
        .hasSize(ColorStandard.values().length)
        .anySatisfy(o -> assertThat(o.code()).isEqualTo("ivory"));
  }
}
