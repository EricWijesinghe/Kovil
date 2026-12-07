package com.kovil.catalog.internal;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Keyword-count rules. Confidence drops to a low value on ties so the embedding fallback runs. */
final class CategoryRules {

  static final double AUTO_ACCEPT = 0.6;
  private static final double TIE_CONFIDENCE = 0.3;
  private static final double BASE = 0.4;
  private static final double PER_HIT = 0.2;
  private static final double CAP = 0.95;

  /** Best slug and confidence in [0,1]. Empty when no keyword matched. */
  record Match(String slug, double confidence) {}

  Optional<Match> classify(String text) {
    String lower = text.toLowerCase(Locale.ROOT);
    Map<String, Integer> hits = new HashMap<>();
    CategoryKeywords.BY_SLUG.forEach(
        (slug, words) -> {
          int n = (int) words.stream().filter(lower::contains).count();
          if (n > 0) {
            hits.put(slug, n);
          }
        });
    return best(hits);
  }

  private static Optional<Match> best(Map<String, Integer> hits) {
    return hits.entrySet().stream()
        .max(Map.Entry.comparingByValue())
        .map(top -> new Match(top.getKey(), confidence(top.getValue(), hits, top.getKey())));
  }

  private static double confidence(int top, Map<String, Integer> hits, String slug) {
    int second =
        hits.entrySet().stream()
            .filter(e -> !e.getKey().equals(slug))
            .mapToInt(Map.Entry::getValue)
            .max()
            .orElse(0);
    if (top == second) {
      return TIE_CONFIDENCE;
    }
    return Math.min(CAP, BASE + PER_HIT * top);
  }
}
