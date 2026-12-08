package com.kovil.solution.internal;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** API key generation and hashing. Keys are 256-bit random, so a plain SHA-256 hash is enough. */
final class SolutionKeys {

  static final String PREFIX = "kvl_";
  private static final int KEY_BYTES = 32;
  private static final int DISPLAY_CHARS = 4;
  private static final SecureRandom RANDOM = new SecureRandom();

  private SolutionKeys() {}

  static String generate() {
    byte[] raw = new byte[KEY_BYTES];
    RANDOM.nextBytes(raw);
    return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
  }

  static String hash(String key) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is unavailable", e);
    }
  }

  /** Non-secret part shown in the list view so the seller can tell keys apart. */
  static String displayPrefix(String key) {
    return key.substring(0, PREFIX.length() + DISPLAY_CHARS);
  }
}
