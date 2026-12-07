package com.kovil.telecom.internal;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * HMAC-SHA256 over {@code timestamp + "." + body}, sent as {@code v1=<hex>}. Both directions use
 * it.
 */
final class PartnerSigner {

  static final long TOLERANCE_SECONDS = 300;
  private static final String ALGORITHM = "HmacSHA256";

  private PartnerSigner() {}

  static String sign(String secret, long timestamp, byte[] body) {
    return "v1=" + HexFormat.of().formatHex(mac(secret, timestamp, body));
  }

  /**
   * Rejects missing headers, stale timestamps (replay window) and any mismatch, in constant time.
   */
  static boolean verify(
      String secret, String timestamp, String signature, byte[] body, long nowSeconds) {
    if (timestamp == null || signature == null) {
      return false;
    }
    long sentAt;
    try {
      sentAt = Long.parseLong(timestamp.trim());
    } catch (NumberFormatException e) {
      return false;
    }
    if (Math.abs(nowSeconds - sentAt) > TOLERANCE_SECONDS) {
      return false;
    }
    byte[] expected = sign(secret, sentAt, body).getBytes(StandardCharsets.UTF_8);
    return MessageDigest.isEqual(expected, signature.trim().getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] mac(String secret, long timestamp, byte[] body) {
    try {
      Mac mac = Mac.getInstance(ALGORITHM);
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
      mac.update((timestamp + ".").getBytes(StandardCharsets.UTF_8));
      return mac.doFinal(body);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("HmacSHA256 unavailable", e);
    }
  }
}
