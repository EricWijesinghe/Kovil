package com.kovil.shared.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class BlindIndexTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  private final BlindIndex index = new BlindIndex(new CryptoProperties(KEY, KEY));

  @Test
  void deterministicForSameInput() {
    assertThat(index.of("email", "a@b.co")).isEqualTo(index.of("email", "a@b.co")).hasSize(64);
  }

  @Test
  void domainSeparatesIdenticalValues() {
    assertThat(index.of("email", "x")).isNotEqualTo(index.of("otp", "x"));
  }

  @Test
  void differentKeyGivesDifferentIndex() {
    String other =
        Base64.getEncoder()
            .encodeToString(
                new byte[] {
                  1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23,
                  24, 25, 26, 27, 28, 29, 30, 31, 32
                });
    BlindIndex rekeyed = new BlindIndex(new CryptoProperties(KEY, other));

    assertThat(rekeyed.of("email", "a@b.co")).isNotEqualTo(index.of("email", "a@b.co"));
  }
}
