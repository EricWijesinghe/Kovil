package com.kovil.notify.internal;

import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Web Push message encryption (RFC 8291, aes128gcm per RFC 8188) and P-256 key helpers for VAPID
 * (RFC 8292). JDK crypto only; one record per message.
 */
final class WebPushCrypto {

  static final int RECORD_SIZE = 4096;
  private static final int POINT_LENGTH = 65;
  private static final int SCALAR_LENGTH = 32;
  private static final int SALT_LENGTH = 16;
  private static final int KEY_LENGTH = 16;
  private static final int NONCE_LENGTH = 12;
  private static final int TAG_BITS = 128;
  private static final byte LAST_RECORD = 0x02;
  private static final String CURVE = "secp256r1";
  private static final SecureRandom RANDOM = new SecureRandom();

  private WebPushCrypto() {}

  /** Encrypts one push message for a browser subscription (p256dh + auth from PushSubscription). */
  static byte[] encrypt(byte[] payload, byte[] uaPublic, byte[] authSecret)
      throws GeneralSecurityException {
    byte[] salt = new byte[SALT_LENGTH];
    RANDOM.nextBytes(salt);
    return encrypt(payload, uaPublic, authSecret, newKeyPair(), salt);
  }

  static byte[] encrypt(
      byte[] payload, byte[] uaPublic, byte[] authSecret, KeyPair asKeys, byte[] salt)
      throws GeneralSecurityException {
    byte[] asPublic = encodePoint((ECPublicKey) asKeys.getPublic());
    KeyAgreement ecdh = KeyAgreement.getInstance("ECDH");
    ecdh.init(asKeys.getPrivate());
    ecdh.doPhase(publicKey(uaPublic), true);
    byte[] ecdhSecret = ecdh.generateSecret();

    byte[] prkKey = hmac(authSecret, ecdhSecret);
    byte[] keyInfo =
        concat(
            "WebPush: info".getBytes(StandardCharsets.US_ASCII),
            new byte[] {0},
            uaPublic,
            asPublic);
    byte[] ikm = hmac(prkKey, concat(keyInfo, new byte[] {1}));
    byte[] prk = hmac(salt, ikm);
    byte[] cek = Arrays.copyOf(hmac(prk, info("Content-Encoding: aes128gcm")), KEY_LENGTH);
    byte[] nonce = Arrays.copyOf(hmac(prk, info("Content-Encoding: nonce")), NONCE_LENGTH);

    Cipher gcm = Cipher.getInstance("AES/GCM/NoPadding");
    gcm.init(
        Cipher.ENCRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(TAG_BITS, nonce));
    byte[] cipherText = gcm.doFinal(concat(payload, new byte[] {LAST_RECORD}));

    ByteBuffer header = ByteBuffer.allocate(SALT_LENGTH + 4 + 1 + POINT_LENGTH);
    header.put(salt).putInt(RECORD_SIZE).put((byte) POINT_LENGTH).put(asPublic);
    return concat(header.array(), cipherText);
  }

  static KeyPair newKeyPair() throws GeneralSecurityException {
    KeyPairGenerator gen = KeyPairGenerator.getInstance("EC");
    gen.initialize(new ECGenParameterSpec(CURVE), RANDOM);
    return gen.generateKeyPair();
  }

  /** Uncompressed point (0x04 || X || Y) to a P-256 public key; rejects points not on the curve. */
  static PublicKey publicKey(byte[] uncompressed) throws GeneralSecurityException {
    if (uncompressed.length != POINT_LENGTH || uncompressed[0] != 0x04) {
      throw new GeneralSecurityException("not an uncompressed P-256 point");
    }
    BigInteger x = new BigInteger(1, Arrays.copyOfRange(uncompressed, 1, 1 + SCALAR_LENGTH));
    BigInteger y =
        new BigInteger(1, Arrays.copyOfRange(uncompressed, 1 + SCALAR_LENGTH, POINT_LENGTH));
    return KeyFactory.getInstance("EC")
        .generatePublic(new ECPublicKeySpec(new ECPoint(x, y), params()));
  }

  /** Raw 32-byte private scalar (as in VAPID key pairs) to a P-256 private key. */
  static PrivateKey privateKey(byte[] scalar) throws GeneralSecurityException {
    if (scalar.length != SCALAR_LENGTH) {
      throw new GeneralSecurityException("VAPID private key must be 32 bytes");
    }
    return KeyFactory.getInstance("EC")
        .generatePrivate(new ECPrivateKeySpec(new BigInteger(1, scalar), params()));
  }

  static byte[] encodePoint(ECPublicKey key) {
    byte[] out = new byte[POINT_LENGTH];
    out[0] = 0x04;
    copyScalar(key.getW().getAffineX(), out, 1);
    copyScalar(key.getW().getAffineY(), out, 1 + SCALAR_LENGTH);
    return out;
  }

  private static void copyScalar(BigInteger v, byte[] out, int offset) {
    byte[] raw = v.toByteArray();
    int start = Math.max(0, raw.length - SCALAR_LENGTH);
    int len = raw.length - start;
    System.arraycopy(raw, start, out, offset + SCALAR_LENGTH - len, len);
  }

  private static ECParameterSpec params() throws GeneralSecurityException {
    AlgorithmParameters p = AlgorithmParameters.getInstance("EC");
    p.init(new ECGenParameterSpec(CURVE));
    return p.getParameterSpec(ECParameterSpec.class);
  }

  private static byte[] info(String label) {
    return concat(label.getBytes(StandardCharsets.US_ASCII), new byte[] {0, 1});
  }

  static byte[] hmac(byte[] key, byte[] data) throws GeneralSecurityException {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(key, "HmacSHA256"));
    return mac.doFinal(data);
  }

  static byte[] concat(byte[]... parts) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    for (byte[] p : parts) {
      out.writeBytes(p);
    }
    return out.toByteArray();
  }
}
