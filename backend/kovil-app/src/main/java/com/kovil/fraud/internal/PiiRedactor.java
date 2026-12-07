package com.kovil.fraud.internal;

import java.util.regex.Pattern;

/** Masks personal data before any text leaves for a model. Applied to every prompt (ADR-037). */
final class PiiRedactor {

  private static final Pattern EMAIL =
      Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
  private static final Pattern RRN = Pattern.compile("\\b\\d{6}-?[1-8]\\d{6}\\b");
  private static final Pattern CARD = Pattern.compile("\\b(?:\\d[ -]?){13,16}\\b");
  private static final Pattern PHONE =
      Pattern.compile("(?:\\+?82[- ]?)?0?1[016-9][- ]?\\d{3,4}[- ]?\\d{4}");

  private PiiRedactor() {}

  static String redact(String text) {
    String out = EMAIL.matcher(text).replaceAll("[EMAIL]");
    out = RRN.matcher(out).replaceAll("[RRN]");
    out = CARD.matcher(out).replaceAll("[CARD]");
    return PHONE.matcher(out).replaceAll("[PHONE]");
  }
}
