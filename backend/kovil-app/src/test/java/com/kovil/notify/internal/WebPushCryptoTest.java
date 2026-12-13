package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.interfaces.ECPublicKey;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

/** Round-trips RFC 8291 encryption by decrypting as the browser (user agent) would. */
class WebPushCryptoTest {

  @Test
  void browserCanDecryptTheMessage() throws Exception {
    KeyPair ua = WebPushCrypto.newKeyPair();
    byte[] uaPublic = WebPushCrypto.encodePoint((ECPublicKey) ua.getPublic());
    byte[] auth = new byte[16];
    Arrays.fill(auth, (byte) 7);
    byte[] payload = "{\"title\":\"Shipped\"}".getBytes(StandardCharsets.UTF_8);

    byte[] message = WebPushCrypto.encrypt(payload, uaPublic, auth);

    assertThat(decrypt(message, ua, uaPublic, auth)).isEqualTo(payload);
  }

  @Test
  void headerCarriesSaltRecordSizeAndServerKey() throws Exception {
    KeyPair ua = WebPushCrypto.newKeyPair();
    byte[] uaPublic = WebPushCrypto.encodePoint((ECPublicKey) ua.getPublic());

    byte[] message = WebPushCrypto.encrypt(new byte[] {1}, uaPublic, new byte[16]);

    ByteBuffer header = ByteBuffer.wrap(message);
    header.position(16);
    assertThat(header.getInt()).isEqualTo(WebPushCrypto.RECORD_SIZE);
    assertThat(header.get()).isEqualTo((byte) 65);
    assertThat(header.get()).isEqualTo((byte) 0x04);
  }

  @Test
  void rejectsKeysThatAreNotUncompressedP256Points() {
    assertThatThrownBy(() -> WebPushCrypto.publicKey(new byte[10]))
        .isInstanceOf(GeneralSecurityException.class);
    assertThatThrownBy(() -> WebPushCrypto.privateKey(new byte[31]))
        .isInstanceOf(GeneralSecurityException.class);
  }

  private static byte[] decrypt(byte[] message, KeyPair ua, byte[] uaPublic, byte[] auth)
      throws Exception {
    byte[] salt = Arrays.copyOfRange(message, 0, 16);
    byte[] asPublic = Arrays.copyOfRange(message, 21, 86);
    byte[] cipherText = Arrays.copyOfRange(message, 86, message.length);
    KeyAgreement ecdh = KeyAgreement.getInstance("ECDH");
    ecdh.init(ua.getPrivate());
    ecdh.doPhase(WebPushCrypto.publicKey(asPublic), true);
    byte[] prkKey = WebPushCrypto.hmac(auth, ecdh.generateSecret());
    byte[] keyInfo =
        WebPushCrypto.concat(
            "WebPush: info".getBytes(StandardCharsets.US_ASCII),
            new byte[] {0},
            uaPublic,
            asPublic);
    byte[] ikm = WebPushCrypto.hmac(prkKey, WebPushCrypto.concat(keyInfo, new byte[] {1}));
    byte[] prk = WebPushCrypto.hmac(salt, ikm);
    byte[] cek = Arrays.copyOf(WebPushCrypto.hmac(prk, label("Content-Encoding: aes128gcm")), 16);
    byte[] nonce = Arrays.copyOf(WebPushCrypto.hmac(prk, label("Content-Encoding: nonce")), 12);
    Cipher gcm = Cipher.getInstance("AES/GCM/NoPadding");
    gcm.init(Cipher.DECRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
    byte[] plain = gcm.doFinal(cipherText);
    assertThat(plain[plain.length - 1]).isEqualTo((byte) 0x02);
    return Arrays.copyOf(plain, plain.length - 1);
  }

  private static byte[] label(String s) {
    return WebPushCrypto.concat(s.getBytes(StandardCharsets.US_ASCII), new byte[] {0, 1});
  }
}
