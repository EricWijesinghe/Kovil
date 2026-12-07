package com.kovil.catalog.internal;

import java.util.List;
import java.util.regex.Pattern;

/** Masks personal identifiers before text reaches an embedding model (ADR-037: no PII overseas). */
final class QueryRedactor {

  static final String MASK = "[redacted]";

  private static final List<Pattern> PATTERNS =
      List.of(
          Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"),
          // card numbers and resident registration numbers (13 to 19 digits, optional separators)
          Pattern.compile("(?<!\\d)(?:\\d[ -]?){13,19}(?!\\d)"),
          // KR mobile and landline numbers, e.g. 010-1234-5678, 02 123 4567
          Pattern.compile("(?<!\\d)0\\d{1,2}[ -]?\\d{3,4}[ -]?\\d{4}(?!\\d)"));

  private QueryRedactor() {}

  static String redact(String text) {
    if (text == null) {
      return null;
    }
    String out = text;
    for (Pattern p : PATTERNS) {
      out = p.matcher(out).replaceAll(MASK);
    }
    return out;
  }
}
