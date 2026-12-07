package com.kovil.taxinvoice.internal;

import java.util.regex.Pattern;

/** Format checks and masking for business registration and cash receipt identity numbers. */
final class Identifiers {

  static final String INCOME_DEDUCTION = "INCOME_DEDUCTION";
  static final String EXPENSE_PROOF = "EXPENSE_PROOF";

  private static final Pattern BRN = Pattern.compile("\\d{10}");
  private static final Pattern PHONE = Pattern.compile("01[016789]\\d{7,8}");
  private static final Pattern CARD = Pattern.compile("\\d{16}");
  private static final int KEEP_TAIL = 4;

  private Identifiers() {}

  /** Strips hyphens and spaces; returns null when the result is not 10 digits. */
  static String brn(String raw) {
    if (raw == null) {
      return null;
    }
    String digits = raw.replaceAll("[\\s-]", "");
    return BRN.matcher(digits).matches() ? digits : null;
  }

  /** Income deduction takes a phone or cash receipt card; expense proof takes a BRN. */
  static boolean validIdentity(String purpose, String value) {
    return switch (purpose) {
      case INCOME_DEDUCTION -> PHONE.matcher(value).matches() || CARD.matcher(value).matches();
      case EXPENSE_PROOF -> BRN.matcher(value).matches();
      default -> false;
    };
  }

  static String mask(String value) {
    if (value.length() <= KEEP_TAIL) {
      return "*".repeat(value.length());
    }
    String tail = value.substring(value.length() - KEEP_TAIL);
    return "*".repeat(value.length() - KEEP_TAIL) + tail;
  }
}
