package com.kovil.auth.internal;

import com.kovil.shared.crypto.BlindIndex;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Server-issued device ids in the form {@code <random>.<HMAC>}. A client cannot mint one that
 * verifies, so per-device OTP caps apply only to ids this server handed out.
 */
@Component
class DeviceIds {

  private static final String DOMAIN = "device";
  private static final int ID_BYTES = 16;

  private final BlindIndex blindIndex;
  private final SecureRandom random = new SecureRandom();

  DeviceIds(BlindIndex blindIndex) {
    this.blindIndex = blindIndex;
  }

  String issue() {
    byte[] raw = new byte[ID_BYTES];
    random.nextBytes(raw);
    String id = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    return id + '.' + blindIndex.of(DOMAIN, id);
  }

  /** The bare id when the header carries a valid signature, otherwise empty. */
  Optional<String> verify(String header) {
    if (header == null) {
      return Optional.empty();
    }
    int dot = header.lastIndexOf('.');
    if (dot <= 0) {
      return Optional.empty();
    }
    String id = header.substring(0, dot);
    byte[] expected = blindIndex.of(DOMAIN, id).getBytes(StandardCharsets.UTF_8);
    byte[] given = header.substring(dot + 1).getBytes(StandardCharsets.UTF_8);
    return MessageDigest.isEqual(expected, given) ? Optional.of(id) : Optional.empty();
  }
}
