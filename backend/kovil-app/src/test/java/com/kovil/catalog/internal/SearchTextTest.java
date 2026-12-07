package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SearchTextTest {

  @Test
  void foldsWidthAndCollapsesSpaces() {
    assertThat(SearchText.normalize("  ＬＩＮＥＮ   Shirt\u200B ")).isEqualTo("linen shirt");
  }

  @Test
  void blankQueryIsNull() {
    assertThat(SearchText.normalize(null)).isNull();
    assertThat(SearchText.normalize(" \t ")).isNull();
  }

  @Test
  void composesHangulJamo() {
    String decomposed = "\u1100\u1161\u11AB";
    assertThat(SearchText.normalize(decomposed)).isEqualTo("간");
  }

  @Test
  void escapesLikeWildcards() {
    assertThat(SearchText.escapeLike("50%_off\\")).isEqualTo("50\\%\\_off\\\\");
  }
}
