package com.kovil.promo.internal;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/** Coupon code normalization, hashing and generation. Only the SHA-256 hex digest is stored. */
final class CouponCodes {

  static final Pattern VALID = Pattern.compile("[A-Z0-9-]{4,32}");
  // shortcut: generated codes use a 31-symbol alphabet with no 0/O/1/I lookalikes; 10 chars is ~50
  // bits.
  private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  private static final int GENERATED_LENGTH = 10;
  private static final SecureRandom RANDOM = new SecureRandom();

  private CouponCodes() {}

  static String normalize(String raw) {
    return raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
  }

  static boolean isValid(String normalized) {
    return VALID.matcher(normalized).matches();
  }

  static String hash(String normalized) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(normalized.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }

  static String generate() {
    StringBuilder code = new StringBuilder(GENERATED_LENGTH);
    for (int i = 0; i < GENERATED_LENGTH; i++) {
      code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
    }
    return code.toString();
  }
}
