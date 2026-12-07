package com.kovil.integration.toss;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class TossConfigTest {

  @Test
  void rejectsLiveKeyOutsideProd() {
    assertThatThrownBy(() -> TossConfig.checkKeyEnvironment("live_sk_x", false))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void rejectsTestKeyInProd() {
    assertThatThrownBy(() -> TossConfig.checkKeyEnvironment("test_sk_x", true))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void acceptsMatchingKeysAndBlankKey() {
    assertThatCode(() -> TossConfig.checkKeyEnvironment("test_sk_x", false))
        .doesNotThrowAnyException();
    assertThatCode(() -> TossConfig.checkKeyEnvironment("live_sk_x", true))
        .doesNotThrowAnyException();
    assertThatCode(() -> TossConfig.checkKeyEnvironment("", true)).doesNotThrowAnyException();
  }
}
