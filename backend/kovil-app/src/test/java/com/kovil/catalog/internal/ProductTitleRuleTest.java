package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProductTitleRuleTest {

  @Test
  void brandPrefixedTitlePasses() {
    assertThat(ProductTitleRule.check("KOVIL Wool Blend Long Coat", "KOVIL")).isEmpty();
  }

  @Test
  void titleMustStartWithBrand() {
    assertThat(ProductTitleRule.check("Wool Coat KOVIL", "KOVIL")).contains("TITLE_BRAND_PREFIX");
  }

  @Test
  void hashtagsAndEmojiAreRejected() {
    assertThat(ProductTitleRule.check("KOVIL #SALE coat", "KOVIL")).contains("TITLE_SYMBOLS");
    assertThat(ProductTitleRule.check("KOVIL coat \uD83D\uDD25", "KOVIL"))
        .contains("TITLE_SYMBOLS");
  }

  @Test
  void lengthIsBounded() {
    assertThat(ProductTitleRule.check("KOV", "KOV")).contains("TITLE_LENGTH");
    assertThat(ProductTitleRule.check("K".repeat(101), "K")).contains("TITLE_LENGTH");
  }
}
