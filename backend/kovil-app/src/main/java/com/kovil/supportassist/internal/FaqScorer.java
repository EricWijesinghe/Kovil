package com.kovil.supportassist.internal;

import com.kovil.supportassist.internal.FaqRepository.FaqPage;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lexical FAQ match: count of shared word tokens. shortcut: whole-token match with no stemming or
 * Korean morphology; upgrade to embedding search once the ai module (F17-01) is available.
 */
final class FaqScorer {

  static final int MIN_MATCHES = 1;
  private static final int MIN_TOKEN_LENGTH = 2;

  private FaqScorer() {}

  static Optional<FaqPage> best(List<FaqPage> pages, String question) {
    Set<String> terms = tokens(question);
    return pages.stream()
        .filter(page -> score(page, terms) >= MIN_MATCHES)
        .max(Comparator.comparingInt(page -> score(page, terms)));
  }

  static int score(FaqPage page, Set<String> terms) {
    Set<String> words = tokens(page.title() + " " + page.bodyText());
    return (int) terms.stream().filter(words::contains).count();
  }

  static Set<String> tokens(String text) {
    return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
        .filter(token -> token.length() >= MIN_TOKEN_LENGTH)
        .collect(Collectors.toUnmodifiableSet());
  }
}
