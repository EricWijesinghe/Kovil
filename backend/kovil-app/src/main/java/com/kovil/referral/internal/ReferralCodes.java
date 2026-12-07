package com.kovil.referral.internal;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Optional;

/** Share codes: 8 chars from a 31-symbol alphabet with no I, L, O, 0 or 1. */
final class ReferralCodes {

  static final int LENGTH = 8;
  private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
  private static final SecureRandom RANDOM = new SecureRandom();

  private ReferralCodes() {}

  static String generate() {
    StringBuilder code = new StringBuilder(LENGTH);
    for (int i = 0; i < LENGTH; i++) {
      code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
    }
    return code.toString();
  }

  /** Extracts the code from a bare value, a {@code ref=} query, or a trailing path segment. */
  static Optional<String> parse(String raw) {
    if (raw == null) {
      return Optional.empty();
    }
    String value = raw.trim();
    int ref = value.indexOf("ref=");
    value =
        ref >= 0
            ? value.substring(ref + "ref=".length())
            : value.substring(value.lastIndexOf('/') + 1);
    String token = value.split("[&#?/]", 2)[0].toUpperCase(Locale.ROOT);
    boolean valid =
        token.length() == LENGTH && token.chars().allMatch(c -> ALPHABET.indexOf(c) >= 0);
    return valid ? Optional.of(token) : Optional.empty();
  }
}
