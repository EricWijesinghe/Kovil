package com.kovil.shared.crypto;

import java.util.Base64;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Key material from environment variables only (never defaults). Both values are base64. The data
 * key must be 32 bytes (AES-256); the blind-index key must be at least 32 bytes.
 */
@ConfigurationProperties("kovil.crypto")
public record CryptoProperties(String dataKey, String blindIndexKey) {

  static final int AES_256_BYTES = 32;
  static final int MIN_HMAC_BYTES = 32;

  public CryptoProperties {
    decodeKey("kovil.crypto.data-key", dataKey, AES_256_BYTES, AES_256_BYTES);
    decodeKey("kovil.crypto.blind-index-key", blindIndexKey, MIN_HMAC_BYTES, Integer.MAX_VALUE);
  }

  /** Validates at startup so a missing or short key stops the app instead of failing later. */
  static byte[] decodeKey(String name, String value, int minBytes, int maxBytes) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException(name + " is required (base64)");
    }
    byte[] bytes;
    try {
      bytes = Base64.getDecoder().decode(value);
    } catch (IllegalArgumentException e) {
      throw new IllegalStateException(name + " is not valid base64", e);
    }
    if (bytes.length < minBytes || bytes.length > maxBytes) {
      throw new IllegalStateException(name + " has an invalid length");
    }
    return bytes;
  }
}
