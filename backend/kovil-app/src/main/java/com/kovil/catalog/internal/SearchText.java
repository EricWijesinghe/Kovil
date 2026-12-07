package com.kovil.catalog.internal;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Query text rules for public search. NFKC folds width and compatibility forms and composes Hangul
 * jamo.
 */
final class SearchText {

  private static final Pattern INVISIBLE = Pattern.compile("[\\u200B-\\u200D\\uFEFF]");
  private static final Pattern SPACES = Pattern.compile("\\s+");

  private SearchText() {}

  /** Returns the normalized query, or null when nothing searchable remains. */
  static String normalize(String raw) {
    if (raw == null) {
      return null;
    }
    String nfkc = Normalizer.normalize(raw, Normalizer.Form.NFKC);
    String cleaned =
        SPACES
            .matcher(INVISIBLE.matcher(nfkc).replaceAll(""))
            .replaceAll(" ")
            .strip()
            .toLowerCase(Locale.ROOT);
    return cleaned.isEmpty() ? null : cleaned;
  }

  /**
   * Escapes LIKE wildcards so user text matches literally (PostgreSQL default escape is backslash).
   */
  static String escapeLike(String text) {
    return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
