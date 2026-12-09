package com.kovil.translation.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SupportedLocalesTest {

  @Test
  void holdsTheTwentyOneAppLocales() {
    assertThat(SupportedLocales.CODES).hasSize(21).contains("en", "ko", "zh-Hans", "tl");
  }

  @Test
  void targetsAreEveryLocaleExceptKorean() {
    assertThat(SupportedLocales.TARGETS)
        .hasSize(20)
        .doesNotContain(SupportedLocales.SOURCE)
        .containsExactlyInAnyOrderElementsOf(
            SupportedLocales.CODES.stream().filter(c -> !"ko".equals(c)).toList());
  }
}
