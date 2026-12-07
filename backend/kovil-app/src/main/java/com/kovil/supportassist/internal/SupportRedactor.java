package com.kovil.supportassist.internal;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Masks personal identifiers before any text reaches retrieval, a model call or a ticket (ADR-037,
 * F17-02). Same rules as the seller assistant's redactor; unify once the ai module owns this.
 */
final class SupportRedactor {

  static final String MASK = "[REDACTED]";
  private static final List<Pattern> PATTERNS =
      List.of(
          Pattern.compile("\\b\\d{6}-?[1-4]\\d{6}\\b"), // resident registration number
          Pattern.compile("\\b(?:\\d[ -]?){12,15}\\d\\b"), // card-like digit runs
          Pattern.compile("01[016789][-\\s]?\\d{3,4}[-\\s]?\\d{4}"), // KR mobile
          Pattern.compile("[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+")); // email

  private SupportRedactor() {}

  static String redact(String value) {
    String out = value;
    for (Pattern pattern : PATTERNS) {
      out = pattern.matcher(out).replaceAll(MASK);
    }
    return out;
  }
}
