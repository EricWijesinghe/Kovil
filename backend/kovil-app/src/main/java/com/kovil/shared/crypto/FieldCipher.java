package com.kovil.shared.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import org.springframework.stereotype.Component;

/**
 * AES-256-GCM field envelope: {@code [version:1][iv:12][ciphertext+tag]}. A fresh random IV per
 * value; tampered or truncated envelopes fail to decrypt.
 */
@Component
public final class FieldCipher {

  static final byte VERSION = 1;
  static final int IV_BYTES = 12;
  static final int TAG_BITS = 128;
  private static final String TRANSFORMATION = "AES/GCM/NoPadding";

  private final DataKeyProvider keys;
  private final SecureRandom random = new SecureRandom();

  public FieldCipher(DataKeyProvider keys) {
    this.keys = keys;
  }

  public byte[] encrypt(String plaintext) {
    byte[] iv = new byte[IV_BYTES];
    random.nextBytes(iv);
    try {
      Cipher cipher = Cipher.getInstance(TRANSFORMATION);
      cipher.init(Cipher.ENCRYPT_MODE, keys.currentKey(), new GCMParameterSpec(TAG_BITS, iv));
      byte[] sealed = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
      return ByteBuffer.allocate(1 + IV_BYTES + sealed.length)
          .put(VERSION)
          .put(iv)
          .put(sealed)
          .array();
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("field encryption failed", e);
    }
  }

  public String decrypt(byte[] envelope) {
    if (envelope == null
        || envelope.length < 1 + IV_BYTES + TAG_BITS / 8
        || envelope[0] != VERSION) {
      throw new IllegalArgumentException("unrecognised field envelope");
    }
    ByteBuffer buf = ByteBuffer.wrap(envelope);
    buf.get();
    byte[] iv = new byte[IV_BYTES];
    buf.get(iv);
    byte[] sealed = new byte[buf.remaining()];
    buf.get(sealed);
    try {
      Cipher cipher = Cipher.getInstance(TRANSFORMATION);
      cipher.init(Cipher.DECRYPT_MODE, keys.currentKey(), new GCMParameterSpec(TAG_BITS, iv));
      return new String(cipher.doFinal(sealed), StandardCharsets.UTF_8);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("field decryption failed", e);
    }
  }
}
