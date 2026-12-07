package com.kovil.shared.crypto;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class CryptoPropertiesTest {

  private static final String KEY32 = Base64.getEncoder().encodeToString(new byte[32]);

  @Test
  void missingDataKeyStopsStartup() {
    assertThatThrownBy(() -> new CryptoProperties(null, KEY32))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("kovil.crypto.data-key");
  }

  @Test
  void dataKeyMustBeExactly32Bytes() {
    String short16 = Base64.getEncoder().encodeToString(new byte[16]);

    assertThatThrownBy(() -> new CryptoProperties(short16, KEY32))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("invalid length");
  }

  @Test
  void blindIndexKeyNeedsAtLeast32Bytes() {
    assertThatThrownBy(() -> new CryptoProperties(KEY32, "AAAA"))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void notBase64IsRejected() {
    assertThatThrownBy(() -> new CryptoProperties(KEY32, "%%%"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("base64");
  }
}
