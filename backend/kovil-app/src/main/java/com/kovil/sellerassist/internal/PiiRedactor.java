package com.kovil.sellerassist.internal;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Masks personal identifiers before any text leaves the request. Mirrors the ai module's redaction
 * (ADR-037, F17-02); replace with that shared redactor once it lands.
 */
final class PiiRedactor {

  private static final String MASK = "[REDACTED]";
  private static final List<Pattern> PATTERNS =
      List.of(
          Pattern.compile(
              "\\b\\d{6}-?[1-8]\\d{6}\\b"), // resident registration number (incl. foreign 5-8)
          Pattern.compile("\\b(?:\\d[ -]?){12,15}\\d\\b"), // card-like digit runs
          Pattern.compile("01[016789][-\\s]?\\d{3,4}[-\\s]?\\d{4}"), // KR mobile
          Pattern.compile("[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+")); // email

  private PiiRedactor() {}

  static String redact(String value) {
    if (value == null) {
      return null;
    }
    String out = value;
    for (Pattern pattern : PATTERNS) {
      out = pattern.matcher(out).replaceAll(MASK);
    }
    return out;
  }
}
