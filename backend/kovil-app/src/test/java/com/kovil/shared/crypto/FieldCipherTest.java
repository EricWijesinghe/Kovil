package com.kovil.shared.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.security.SecureRandom;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class FieldCipherTest {

  private static final byte[] KEY = new byte[32];

  static {
    new SecureRandom().nextBytes(KEY);
  }

  private final FieldCipher cipher = new FieldCipher(() -> new SecretKeySpec(KEY, "AES"));

  @Test
  void roundTripsPlaintext() {
    byte[] sealed = cipher.encrypt("user@example.com");

    assertThat(cipher.decrypt(sealed)).isEqualTo("user@example.com");
    assertThat(new String(sealed, java.nio.charset.StandardCharsets.UTF_8))
        .doesNotContain("example");
  }

  @Test
  void freshIvPerValue() {
    assertThat(cipher.encrypt("same")).isNotEqualTo(cipher.encrypt("same"));
  }

  @Test
  void tamperedEnvelopeFails() {
    byte[] sealed = cipher.encrypt("secret");
    sealed[sealed.length - 1] ^= 0x01;

    assertThatThrownBy(() -> cipher.decrypt(sealed)).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void unknownVersionOrTruncatedEnvelopeRejected() {
    byte[] sealed = cipher.encrypt("secret");
    sealed[0] = 9;

    assertThatThrownBy(() -> cipher.decrypt(sealed)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> cipher.decrypt(new byte[5]))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> cipher.decrypt(null)).isInstanceOf(IllegalArgumentException.class);
  }
}
