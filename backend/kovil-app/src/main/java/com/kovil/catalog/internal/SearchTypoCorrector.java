package com.kovil.catalog.internal;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Corrects each misspelled English word to the closest vocabulary word within two edits. The
 * vocabulary is the term table plus live product title words. shortcut: plain Levenshtein, no
 * keyboard distance or term frequency.
 */
final class SearchTypoCorrector {

  static final int MAX_EDITS = 2;
  static final int MIN_WORD_LENGTH = 4;

  private SearchTypoCorrector() {}

  /** Corrected normalized query against the term table only, or null when no word changes. */
  static String correct(String normalized) {
    return correct(normalized, Set.of());
  }

  /** Corrected normalized query, or null when no word changes. */
  static String correct(String normalized, Collection<String> catalogWords) {
    Set<String> vocabulary = new HashSet<>(SearchTermMap.vocabulary());
    vocabulary.addAll(catalogWords);
    String[] words = normalized.split(" ");
    boolean changed = false;
    for (int i = 0; i < words.length; i++) {
      Optional<String> fix = closest(words[i], vocabulary);
      if (fix.isPresent()) {
        words[i] = fix.get();
        changed = true;
      }
    }
    return changed ? String.join(" ", words) : null;
  }

  private static Optional<String> closest(String word, Set<String> vocabulary) {
    if (word.length() < MIN_WORD_LENGTH || vocabulary.contains(word)) {
      return Optional.empty();
    }
    return vocabulary.stream()
        .map(term -> new Candidate(term, distance(word, term)))
        .filter(c -> c.edits() <= MAX_EDITS)
        .min(Comparator.comparingInt(Candidate::edits).thenComparing(Candidate::term))
        .map(Candidate::term);
  }

  /** Levenshtein distance between two strings (insert, delete, substitute). */
  static int distance(String a, String b) {
    int[] previous = new int[b.length() + 1];
    for (int j = 0; j <= b.length(); j++) {
      previous[j] = j;
    }
    for (int i = 1; i <= a.length(); i++) {
      int[] current = new int[b.length() + 1];
      current[0] = i;
      for (int j = 1; j <= b.length(); j++) {
        int substitute = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
        current[j] = Math.min(substitute, Math.min(previous[j] + 1, current[j - 1] + 1));
      }
      previous = current;
    }
    return previous[b.length()];
  }

  private record Candidate(String term, int edits) {}
}
