package com.kovil.catalog.internal;

import java.util.regex.Pattern;

/** Masks personal data before any text leaves the service (ADR-037: no PII to models). */
final class PiiRedactor {

  private static final String MASK = "[REDACTED]";
  private static final Pattern EMAIL =
      Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+");
  private static final Pattern RRN = Pattern.compile("\\d{6}-?[1-8]\\d{6}");
  private static final Pattern PHONE = Pattern.compile("01[016-9][-.\\s]?\\d{3,4}[-.\\s]?\\d{4}");

  String redact(String text) {
    if (text == null) {
      return "";
    }
    String out = EMAIL.matcher(text).replaceAll(MASK);
    out = RRN.matcher(out).replaceAll(MASK);
    return PHONE.matcher(out).replaceAll(MASK);
  }
}
