package com.kovil.privacy.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * HMAC-SHA256 over (export id, expiry). Without a configured key, signing and checking both fail
 * closed.
 */
@Component
class ExportSigner {

  private static final String ALGORITHM = "HmacSHA256";

  private final byte[] key;
  private final Clock clock;

  ExportSigner(@Value("${kovil.privacy.export.signing-key:}") String key, Clock clock) {
    this.key = key.getBytes(StandardCharsets.UTF_8);
    this.clock = clock;
  }

  String sign(UUID exportId, Instant expiresAt) {
    requireKey();
    return HexFormat.of().formatHex(mac(exportId, expiresAt.getEpochSecond()));
  }

  boolean verify(UUID exportId, long expEpochSecond, String signature) {
    if (key.length == 0 || clock.instant().getEpochSecond() > expEpochSecond) {
      return false;
    }
    byte[] given = parseHexOrNull(signature);
    return given != null && MessageDigest.isEqual(mac(exportId, expEpochSecond), given);
  }

  private static byte[] parseHexOrNull(String hex) {
    try {
      return HexFormat.of().parseHex(hex);
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  private void requireKey() {
    if (key.length == 0) {
      throw new ApiException(
          HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.SERVICE_UNAVAILABLE, "Export signing disabled");
    }
  }

  private byte[] mac(UUID exportId, long expEpochSecond) {
    try {
      Mac mac = Mac.getInstance(ALGORITHM);
      mac.init(new SecretKeySpec(key, ALGORITHM));
      return mac.doFinal((exportId + "." + expEpochSecond).getBytes(StandardCharsets.UTF_8));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("HMAC unavailable", e);
    }
  }
}
