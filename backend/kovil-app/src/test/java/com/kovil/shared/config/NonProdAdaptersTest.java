package com.kovil.shared.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class NonProdAdaptersTest {

  @Test
  void refusesMockUnderProd() {
    var env = new MockEnvironment().withProperty("spring.profiles.active", "prod");

    assertThatThrownBy(() -> NonProdAdapters.refuseInProd(env, "mock payout provider"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("mock payout provider");
  }

  @Test
  void allowsMockOutsideProd() {
    var env = new MockEnvironment().withProperty("spring.profiles.active", "stg");

    assertThatCode(() -> NonProdAdapters.refuseInProd(env, "mock payout provider"))
        .doesNotThrowAnyException();
  }
}
