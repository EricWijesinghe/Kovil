package com.kovil.auth.internal;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** Single-use TOTP fallback codes for staff. Display form is XXXXX-XXXXX; stored form is a hash. */
final class StaffRecoveryCodes {

  static final int COUNT = 10;

  /** Crockford-style alphabet: no I, L, O, U, 0 or 1, so codes read back without confusion. */
  private static final String ALPHABET = "ABCDEFGHJKMNPQRSTVWXYZ23456789";

  private static final int HALF = 5;

  private StaffRecoveryCodes() {}

  static List<String> generate(SecureRandom random) {
    return IntStream.range(0, COUNT).mapToObj(i -> randomCode(random)).toList();
  }

  /** Normalises case, dashes and spaces, then hashes. Equal inputs always give equal hashes. */
  static String hash(String code) {
    String normalized = code.replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      return HexFormat.of().formatHex(digest.digest(normalized.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }

  private static String randomCode(SecureRandom random) {
    StringBuilder out = new StringBuilder(2 * HALF + 1);
    for (int i = 0; i < 2 * HALF; i++) {
      if (i == HALF) {
        out.append('-');
      }
      out.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return out.toString();
  }
}
