package com.kovil.shared.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Envelope encryption for third-party secrets. Each value gets a fresh AES-256 data key; the data
 * key is wrapped by the {@link KeyEncryptionKeyProvider} and both layers carry the owner (setting
 * key) as AAD, so an envelope copied onto another row does not open.
 *
 * <p>Layout v2: {@code [2][kidLen:1][kid][wrapLen:2][wrapped DEK][iv:12][ciphertext+tag]}. Version
 * 1 envelopes (plain {@link FieldCipher}) still open until the startup re-seal rewrites them; they
 * carry no owner binding, so {@link #isCurrent} reports them as stale.
 */
@Component
public final class SecretSealer {

  static final byte VERSION = 2;
  private static final byte LEGACY = 1;
  private static final int DEK_BYTES = 32;
  private static final int IV_BYTES = 12;
  private static final int TAG_BITS = 128;
  private static final int MAX_KID = 255;
  private static final String GCM = "AES/GCM/NoPadding";
  private static final String AAD_PREFIX = "kovil-secret:";

  private final KeyEncryptionKeyProvider kek;
  private final FieldCipher legacy;
  private final SecureRandom random = new SecureRandom();

  public SecretSealer(KeyEncryptionKeyProvider kek, FieldCipher legacy) {
    this.kek = kek;
    this.legacy = legacy;
  }

  public byte[] seal(String owner, String plaintext) {
    byte[] aad = aad(owner);
    byte[] dek = new byte[DEK_BYTES];
    random.nextBytes(dek);
    try {
      byte[] wrapped = kek.wrap(dek, aad);
      byte[] kid = kek.keyId().getBytes(StandardCharsets.UTF_8);
      if (kid.length > MAX_KID || wrapped.length > Short.MAX_VALUE) {
        throw new IllegalStateException("key id or wrapped key too long");
      }
      byte[] iv = new byte[IV_BYTES];
      random.nextBytes(iv);
      Cipher cipher = Cipher.getInstance(GCM);
      cipher.init(
          Cipher.ENCRYPT_MODE, new SecretKeySpec(dek, "AES"), new GCMParameterSpec(TAG_BITS, iv));
      cipher.updateAAD(dataAad(aad, kid));
      byte[] sealed = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
      return ByteBuffer.allocate(1 + 1 + kid.length + 2 + wrapped.length + IV_BYTES + sealed.length)
          .put(VERSION)
          .put((byte) kid.length)
          .put(kid)
          .putShort((short) wrapped.length)
          .put(wrapped)
          .put(iv)
          .put(sealed)
          .array();
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("secret encryption failed", e);
    } finally {
      Arrays.fill(dek, (byte) 0);
    }
  }

  /** Opens an envelope for {@code owner}. Throws on tampering, wrong owner or unknown KEK. */
  public String open(String owner, byte[] envelope) {
    if (envelope == null || envelope.length < 1) {
      throw new IllegalArgumentException("empty secret envelope");
    }
    if (envelope[0] == LEGACY) {
      return legacy.decrypt(envelope);
    }
    if (envelope[0] != VERSION) {
      throw new IllegalArgumentException("unrecognised secret envelope");
    }
    byte[] aad = aad(owner);
    byte[] dek = null;
    try {
      ByteBuffer buf = ByteBuffer.wrap(envelope);
      buf.get();
      byte[] kid = new byte[Byte.toUnsignedInt(buf.get())];
      buf.get(kid);
      byte[] wrapped = new byte[buf.getShort()];
      buf.get(wrapped);
      byte[] iv = new byte[IV_BYTES];
      buf.get(iv);
      byte[] sealed = new byte[buf.remaining()];
      buf.get(sealed);
      if (sealed.length < TAG_BITS / 8) {
        throw new IllegalArgumentException("truncated secret envelope");
      }
      dek = kek.unwrap(new String(kid, StandardCharsets.UTF_8), wrapped, aad);
      Cipher cipher = Cipher.getInstance(GCM);
      cipher.init(
          Cipher.DECRYPT_MODE, new SecretKeySpec(dek, "AES"), new GCMParameterSpec(TAG_BITS, iv));
      cipher.updateAAD(dataAad(aad, kid));
      return new String(cipher.doFinal(sealed), StandardCharsets.UTF_8);
    } catch (java.nio.BufferUnderflowException | NegativeArraySizeException e) {
      throw new IllegalArgumentException("truncated secret envelope", e);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("secret decryption failed", e);
    } finally {
      if (dek != null) {
        Arrays.fill(dek, (byte) 0);
      }
    }
  }

  /** True when the envelope uses the current layout and KEK (no rewrite needed). */
  public boolean isCurrent(byte[] envelope) {
    if (envelope == null || envelope.length < 2 || envelope[0] != VERSION) {
      return false;
    }
    int len = Byte.toUnsignedInt(envelope[1]);
    if (envelope.length < 2 + len) {
      return false;
    }
    return kek.keyId().equals(new String(envelope, 2, len, StandardCharsets.UTF_8));
  }

  /** Data layer AAD: version, key id and owner, so the header is authenticated too. */
  private static byte[] dataAad(byte[] ownerAad, byte[] kid) {
    return ByteBuffer.allocate(2 + kid.length + ownerAad.length)
        .put(VERSION)
        .put((byte) kid.length)
        .put(kid)
        .put(ownerAad)
        .array();
  }

  private static byte[] aad(String owner) {
    if (owner == null || owner.isBlank()) {
      throw new IllegalArgumentException("secret owner is required");
    }
    return (AAD_PREFIX + owner).getBytes(StandardCharsets.UTF_8);
  }
}
