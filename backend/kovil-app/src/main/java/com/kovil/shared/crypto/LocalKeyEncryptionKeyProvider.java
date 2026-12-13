package com.kovil.shared.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Local KEK adapter with a key ring. The current KEK is {@code KOVIL_SECRETS_KEK} (base64, 32
 * bytes); when unset it is derived from the data key with HMAC-SHA256 under a fixed label, so the
 * secret store never shares raw key bytes with field encryption. Older KEKs stay readable: every
 * key in {@code KOVIL_SECRETS_KEK_PREVIOUS} (comma separated) and the data-key derivation, so a
 * rotation never strands stored secrets. Wraps are AES-256-GCM with the caller's AAD.
 */
@Component
public final class LocalKeyEncryptionKeyProvider implements KeyEncryptionKeyProvider {

  private static final Logger LOG = LoggerFactory.getLogger(LocalKeyEncryptionKeyProvider.class);
  static final String DERIVATION_LABEL = "kovil/secrets-kek/v1";
  private static final int KEY_BYTES = 32;
  private static final int IV_BYTES = 12;
  private static final int TAG_BITS = 128;
  private static final int FINGERPRINT_BYTES = 6;
  private static final String GCM = "AES/GCM/NoPadding";

  private final String currentId;
  private final Map<String, SecretKey> ring;
  private final SecureRandom random = new SecureRandom();

  public LocalKeyEncryptionKeyProvider(
      @Value("${kovil.crypto.secrets-kek:}") String kekBase64,
      @Value("${kovil.crypto.secrets-kek-previous:}") String previousBase64,
      @Value("${kovil.crypto.data-key:}") String dataKeyBase64) {
    Map<String, SecretKey> keys = new LinkedHashMap<>();
    byte[] derived =
        dataKeyBase64 == null || dataKeyBase64.isBlank()
            ? null
            : derive(
                CryptoProperties.decodeKey(
                    "kovil.crypto.data-key", dataKeyBase64, KEY_BYTES, KEY_BYTES));
    byte[] current;
    if (kekBase64 != null && !kekBase64.isBlank()) {
      current =
          CryptoProperties.decodeKey("kovil.crypto.secrets-kek", kekBase64, KEY_BYTES, KEY_BYTES);
    } else if (derived != null) {
      LOG.warn(
          "kovil.crypto.secrets-kek is blank: deriving the secret-store KEK from the data key");
      current = derived.clone();
    } else {
      throw new IllegalStateException("kovil.crypto.secrets-kek or kovil.crypto.data-key required");
    }
    this.currentId = add(keys, current);
    if (previousBase64 != null && !previousBase64.isBlank()) {
      for (String old : previousBase64.split(",")) {
        add(
            keys,
            CryptoProperties.decodeKey(
                "kovil.crypto.secrets-kek-previous", old.strip(), KEY_BYTES, KEY_BYTES));
      }
    }
    if (derived != null) {
      add(keys, derived);
    }
    this.ring = Map.copyOf(keys);
  }

  /** Adds a key under its fingerprint id and zeroes the caller's copy. */
  private static String add(Map<String, SecretKey> keys, byte[] raw) {
    String id = "local:" + fingerprint(raw);
    keys.putIfAbsent(id, new SecretKeySpec(raw, "AES"));
    Arrays.fill(raw, (byte) 0);
    return id;
  }

  @Override
  public String keyId() {
    return currentId;
  }

  @Override
  public byte[] wrap(byte[] dataKey, byte[] aad) {
    byte[] iv = new byte[IV_BYTES];
    random.nextBytes(iv);
    try {
      Cipher cipher = Cipher.getInstance(GCM);
      cipher.init(Cipher.ENCRYPT_MODE, ring.get(currentId), new GCMParameterSpec(TAG_BITS, iv));
      cipher.updateAAD(aad);
      byte[] sealed = cipher.doFinal(dataKey);
      return ByteBuffer.allocate(IV_BYTES + sealed.length).put(iv).put(sealed).array();
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("key wrap failed", e);
    }
  }

  @Override
  public byte[] unwrap(String id, byte[] wrapped, byte[] aad) {
    SecretKey kek = ring.get(id);
    if (kek == null) {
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
    } finally {
      Arrays.fill(dataKey, (byte) 0);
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
