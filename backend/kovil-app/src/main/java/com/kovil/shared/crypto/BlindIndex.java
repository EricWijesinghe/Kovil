package com.kovil.shared.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Deterministic keyed index (HMAC-SHA256, hex) for equality lookups over encrypted fields, and for
 * OTP storage. The {@code domain} label separates uses so the same value never collides across
 * them.
 */
@Component
public final class BlindIndex {

  private static final String ALGORITHM = "HmacSHA256";
  private static final char SEPARATOR = '\u001F';

  private final SecretKeySpec key;

  public BlindIndex(CryptoProperties properties) {
    this.key =
        new SecretKeySpec(
            CryptoProperties.decodeKey(
                "kovil.crypto.blind-index-key",
                properties.blindIndexKey(),
                CryptoProperties.MIN_HMAC_BYTES,
                Integer.MAX_VALUE),
            ALGORITHM);
  }

  public String of(String domain, String value) {
    try {
      Mac mac = Mac.getInstance(ALGORITHM);
      mac.init(key);
      byte[] digest = mac.doFinal((domain + SEPARATOR + value).getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("blind index failed", e);
    }
  }
}
