package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SearchTermMapTest {

  @Test
  void mapsKnownEnglishWordsToKoreanAndKeepsUnknownWords() {
    String korean = SearchTermMap.toKorean("wool cardigan hanbok");

    assertThat(korean).isEqualTo("울 가디건 hanbok");
  }

  @Test
  void vocabularyHoldsTheEnglishKeysOnly() {
    assertThat(SearchTermMap.vocabulary()).contains("cardigan", "jacket").doesNotContain("가디건");
  }
}
