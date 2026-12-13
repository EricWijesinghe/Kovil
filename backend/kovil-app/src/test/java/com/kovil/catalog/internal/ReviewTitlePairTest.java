package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** a-today cards pair the original title with its translation (prototype pcardA). */
class ReviewTitlePairTest {

  @Test
  void koreanListingsShowTheEnglishTranslationAndViceVersa() {
    assertThat(ProductViews.translationLang("ko")).isEqualTo("en");
    assertThat(ProductViews.translationLang(null)).isEqualTo("en");
    assertThat(ProductViews.translationLang("en")).isEqualTo("ko");
  }
}
