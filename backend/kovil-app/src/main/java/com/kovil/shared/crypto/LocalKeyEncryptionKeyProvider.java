package com.kovil.shared.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Local KEK adapter. The KEK is {@code KOVIL_SECRETS_KEK} (base64, 32 bytes); when unset it is
 * derived from the data key with HMAC-SHA256 under a fixed label, so the secret store never shares
 * raw key bytes with field encryption. Wraps are AES-256-GCM with the caller's AAD.
 */
@Component
public final class LocalKeyEncryptionKeyProvider implements KeyEncryptionKeyProvider {

  static final String DERIVATION_LABEL = "kovil/secrets-kek/v1";
  private static final int KEY_BYTES = 32;
  private static final int IV_BYTES = 12;
  private static final int TAG_BITS = 128;
  private static final int FINGERPRINT_BYTES = 6;
  private static final String GCM = "AES/GCM/NoPadding";

  private final SecretKey kek;
  private final String keyId;
  private final SecureRandom random = new SecureRandom();

  public LocalKeyEncryptionKeyProvider(
      @Value("${kovil.crypto.secrets-kek:}") String kekBase64,
      @Value("${kovil.crypto.data-key:}") String dataKeyBase64) {
    byte[] raw =
        kekBase64 != null && !kekBase64.isBlank()
            ? CryptoProperties.decodeKey(
                "kovil.crypto.secrets-kek", kekBase64, KEY_BYTES, KEY_BYTES)
            : derive(
                CryptoProperties.decodeKey(
                    "kovil.crypto.data-key", dataKeyBase64, KEY_BYTES, KEY_BYTES));
    this.kek = new SecretKeySpec(raw, "AES");
    this.keyId = "local:" + fingerprint(raw);
  }

  @Override
  public String keyId() {
    return keyId;
  }

  @Override
  public byte[] wrap(byte[] dataKey, byte[] aad) {
    byte[] iv = new byte[IV_BYTES];
    random.nextBytes(iv);
    try {
      Cipher cipher = Cipher.getInstance(GCM);
      cipher.init(Cipher.ENCRYPT_MODE, kek, new GCMParameterSpec(TAG_BITS, iv));
      cipher.updateAAD(aad);
      byte[] sealed = cipher.doFinal(dataKey);
      return ByteBuffer.allocate(IV_BYTES + sealed.length).put(iv).put(sealed).array();
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("key wrap failed", e);
    }
  }

  @Override
  public byte[] unwrap(String id, byte[] wrapped, byte[] aad) {
    if (!keyId.equals(id)) {
      throw new IllegalStateException("envelope sealed under an unknown key-encryption key");
    }
    if (wrapped.length <= IV_BYTES) {
      throw new IllegalStateException("wrapped key too short");
    }
    try {
      Cipher cipher = Cipher.getInstance(GCM);
      cipher.init(Cipher.DECRYPT_MODE, kek, new GCMParameterSpec(TAG_BITS, wrapped, 0, IV_BYTES));
      cipher.updateAAD(aad);
      return cipher.doFinal(wrapped, IV_BYTES, wrapped.length - IV_BYTES);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("key unwrap failed", e);
    }
  }

  private static byte[] derive(byte[] dataKey) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(dataKey, "HmacSHA256"));
      return mac.doFinal(DERIVATION_LABEL.getBytes(StandardCharsets.UTF_8));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("KEK derivation failed", e);
    }
  }

  /** Short public fingerprint: SHA-256 of a label plus the key, never the key itself. */
  private static String fingerprint(byte[] raw) {
    try {
      MessageDigest sha = MessageDigest.getInstance("SHA-256");
      sha.update("kovil/kek-id".getBytes(StandardCharsets.UTF_8));
      byte[] digest = sha.digest(raw);
      return HexFormat.of().formatHex(digest, 0, FINGERPRINT_BYTES);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }
}
