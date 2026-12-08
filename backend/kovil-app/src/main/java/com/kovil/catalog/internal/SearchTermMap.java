package com.kovil.catalog.internal;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * English shopping words and their Korean catalog terms. Query side only: an English query also
 * matches Korean titles. shortcut: word-by-word table, no phrases or inflection; grow it from
 * search logs before adding phrase rules.
 */
final class SearchTermMap {

  private static final Map<String, String> EN_TO_KO =
      Map.ofEntries(
          Map.entry("cardigan", "가디건"),
          Map.entry("coat", "코트"),
          Map.entry("jacket", "자켓"),
          Map.entry("knit", "니트"),
          Map.entry("vest", "조끼"),
          Map.entry("pullover", "풀오버"),
          Map.entry("sweater", "스웨터"),
          Map.entry("hoodie", "후드"),
          Map.entry("denim", "데님"),
          Map.entry("shirt", "셔츠"),
          Map.entry("skirt", "스커트"),
          Map.entry("pants", "바지"),
          Map.entry("dress", "원피스"),
          Map.entry("padding", "패딩"),
          Map.entry("shoes", "신발"),
          Map.entry("loafers", "로퍼"),
          Map.entry("sneakers", "스니커즈"),
          Map.entry("bag", "가방"),
          Map.entry("muffler", "머플러"),
          Map.entry("wool", "울"),
          Map.entry("cotton", "면"),
          Map.entry("sun", "선"),
          Map.entry("cream", "크림"),
          Map.entry("lip", "립"),
          Map.entry("tint", "틴트"));

  private SearchTermMap() {}

  /** English words the typo corrector matches against. */
  static Set<String> vocabulary() {
    return EN_TO_KO.keySet();
  }

  /**
   * Normalized query with each known English word replaced by its Korean term; other words pass.
   */
  static String toKorean(String normalized) {
    return Arrays.stream(normalized.split(" "))
        .map(word -> EN_TO_KO.getOrDefault(word, word))
        .collect(Collectors.joining(" "));
  }
}
