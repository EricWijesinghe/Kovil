package com.kovil.integration.tosspayout.internal;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * JWE compact serialization for Toss 지급대행 bodies: alg=dir, enc=A256GCM, key = the 64-hex security
 * key (docs/guides/v2/payouts). Header is the AAD. Only the wire format is verified by unit tests;
 * the header field set follows the guide text.
 */
final class TossJwe {

  private static final SecureRandom RANDOM = new SecureRandom();
  private static final int IV_BYTES = 12;
  private static final int TAG_BITS = 128;
  private static final int TAG_BYTES = TAG_BITS / Byte.SIZE;
  private static final int KEY_BYTES = 32;
  private static final DateTimeFormatter IAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");
  private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder B64D = Base64.getUrlDecoder();

  private final SecretKeySpec key;
  private final Clock clock;

  TossJwe(String securityKeyHex, Clock clock) {
    if (securityKeyHex.length() != KEY_BYTES * 2) {
      throw new IllegalStateException("toss payout security key must be 64 hex characters");
    }
    this.key = new SecretKeySpec(HexFormat.of().parseHex(securityKeyHex), "AES");
    this.clock = clock;
  }

  String encrypt(String plaintext) {
    String header =
        B64.encodeToString(
            ("{\"alg\":\"dir\",\"enc\":\"A256GCM\",\"iat\":\""
                    + OffsetDateTime.now(clock).format(IAT)
                    + "\",\"nonce\":\""
                    + UUID.randomUUID()
                    + "\"}")
                .getBytes(StandardCharsets.US_ASCII));
    byte[] iv = new byte[IV_BYTES];
    RANDOM.nextBytes(iv);
    byte[] sealed =
        run(Cipher.ENCRYPT_MODE, iv, header, plaintext.getBytes(StandardCharsets.UTF_8));
    int split = sealed.length - TAG_BYTES;
    return String.join(
        ".",
        header,
        "",
        B64.encodeToString(iv),
        B64.encodeToString(Arrays.copyOf(sealed, split)),
        B64.encodeToString(Arrays.copyOfRange(sealed, split, sealed.length)));
  }

  String decrypt(String compact) {
    String[] parts = compact.split("\\.", -1);
    if (parts.length != 5 || !parts[1].isEmpty()) {
      throw new IllegalStateException("not a dir/A256GCM JWE compact token");
    }
    byte[] iv = B64D.decode(parts[2]);
    byte[] body = B64D.decode(parts[3]);
    byte[] tag = B64D.decode(parts[4]);
    byte[] sealed = new byte[body.length + tag.length];
    System.arraycopy(body, 0, sealed, 0, body.length);
    System.arraycopy(tag, 0, sealed, body.length, tag.length);
    return new String(run(Cipher.DECRYPT_MODE, iv, parts[0], sealed), StandardCharsets.UTF_8);
  }

  static boolean isCompact(String body) {
    return body.chars().filter(c -> c == '.').count() == 4;
  }

  private byte[] run(int mode, byte[] iv, String aad, byte[] input) {
    try {
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, iv));
      cipher.updateAAD(aad.getBytes(StandardCharsets.US_ASCII));
      return cipher.doFinal(input);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("toss payout JWE failed", e);
    }
  }
}
