package com.kovil.integration.solapi.internal;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * SOLAPI request signing: {@code HMAC-SHA256 apiKey, date, salt, signature} where the signature is
 * HMAC-SHA256(apiSecret, date + salt) in hex. UNVERIFIED against SOLAPI docs; confirm in the P3
 * spike.
 */
public final class SolapiAuth {

  private static final String ALGORITHM = "HmacSHA256";

  private SolapiAuth() {}

  public static String header(String apiKey, String apiSecret, String date, String salt) {
    String signature = hmacHex(apiSecret, date + salt);
    return "HMAC-SHA256 apiKey="
        + apiKey
        + ", date="
        + date
        + ", salt="
        + salt
        + ", signature="
        + signature;
  }

  static String newSalt() {
    return UUID.randomUUID().toString().replace("-", "");
  }

  static String hmacHex(String key, String data) {
    try {
      Mac mac = Mac.getInstance(ALGORITHM);
      mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), ALGORITHM));
      return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("HMAC-SHA256 unavailable", e);
    }
  }
}
