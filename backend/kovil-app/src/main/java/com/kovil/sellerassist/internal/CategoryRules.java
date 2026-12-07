package com.kovil.sellerassist.internal;

import java.util.List;
import java.util.regex.Pattern;

/** First-match keyword rules that suggest a category code and size-chart template. */
final class CategoryRules {

  static final CategorySuggestion FALLBACK = new CategorySuggestion("GENERAL", "NONE");

  private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
  private static final List<Rule> RULES =
      List.of(
          rule(
              "\\b(shirt|tee|hoodie|jacket)s?\\b|셔츠|티셔츠|자켓|재킷|上衣|áo", "APPAREL_TOP", "SIZE_TOP_KR"),
          rule("\\b(pants|jeans|skirt)\\b|바지|치마|裤|quần", "APPAREL_BOTTOM", "SIZE_BOTTOM_KR"),
          rule("\\b(shoes?|sneakers?)\\b|신발|운동화|鞋|giày", "FOOTWEAR", "SIZE_FOOTWEAR_MM"),
          rule("\\b(bags?|backpack)\\b|가방|包|túi", "BAG", "ONE_SIZE"));

  private CategoryRules() {}

  record CategorySuggestion(String code, String sizeChartTemplate) {}

  static CategorySuggestion suggest(String text) {
    for (Rule rule : RULES) {
      if (rule.pattern().matcher(text).find()) {
        return rule.suggestion();
      }
    }
    return FALLBACK;
  }

  private static Rule rule(String regex, String code, String sizeChart) {
    return new Rule(Pattern.compile(regex, FLAGS), new CategorySuggestion(code, sizeChart));
  }

  private record Rule(Pattern pattern, CategorySuggestion suggestion) {}
}
