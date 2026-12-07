package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CategoryRulesTest {

  private final CategoryRules rules = new CategoryRules();

  @Test
  void koreanKeywordsPickTheClothingSlug() {
    var match = rules.classify("여름 반팔 티셔츠 블라우스");

    assertThat(match).isPresent();
    assertThat(match.get().slug()).isEqualTo("tops");
    assertThat(match.get().confidence()).isGreaterThanOrEqualTo(CategoryRules.AUTO_ACCEPT);
  }

  @Test
  void englishKeywordsAreCaseInsensitive() {
    var match = rules.classify("Leather BACKPACK with laptop sleeve");

    assertThat(match.map(CategoryRules.Match::slug)).contains("bags");
  }

  @Test
  void tieBetweenCategoriesGivesLowConfidence() {
    var match = rules.classify("dress shirt");

    assertThat(match.map(CategoryRules.Match::confidence))
        .hasValueSatisfying(c -> assertThat(c).isLessThan(CategoryRules.AUTO_ACCEPT));
  }

  @Test
  void noKeywordMeansNoSuggestion() {
    assertThat(rules.classify("kitchen knife set")).isEmpty();
  }
}
