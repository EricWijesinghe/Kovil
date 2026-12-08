package com.kovil.integration.juso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.address.api.AddressLang;
import com.kovil.address.api.AddressSearchUnavailableException;
import com.kovil.integration.FakeIntegrationCredentials;
import java.time.Clock;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Unset juso is dormant: no network, clear refusal, toggle and control-center key honoured. */
class JusoDormantTest {

  private static final String CONFM = "integrations.juso.confm_key";

  @Test
  void juso_withoutAnyKey_isUnavailableWithoutCallingOut() {
    JusoProperties props =
        new JusoProperties(
            "https://juso.example.invalid",
            "",
            Duration.ofSeconds(1),
            Duration.ofSeconds(1),
            1,
            Duration.ofMillis(1));
    JusoHttpAdapter adapter =
        new JusoHttpAdapter(props, new FakeIntegrationCredentials(), Clock.systemUTC());

    assertThatThrownBy(() -> adapter.search(AddressLang.KO, "세종대로", 1, 5))
        .isInstanceOf(AddressSearchUnavailableException.class);
    assertThat(adapter.ping("세종대로 110")).isFalse();
  }

  @Test
  void juso_disabledToggle_hidesEnvKey() {
    JusoProperties props =
        new JusoProperties(
            "https://juso.example.invalid",
            "env-key",
            Duration.ofSeconds(1),
            Duration.ofSeconds(1),
            1,
            Duration.ofMillis(1));
    JusoHttpAdapter adapter =
        new JusoHttpAdapter(
            props, new FakeIntegrationCredentials().disable("juso"), Clock.systemUTC());

    assertThat(adapter.confmKey()).isEmpty();
  }

  @Test
  void juso_controlCenterKey_winsOverEnv() {
    JusoProperties props =
        new JusoProperties(
            "https://juso.example.invalid",
            "env-key",
            Duration.ofSeconds(1),
            Duration.ofSeconds(1),
            1,
            Duration.ofMillis(1));
    JusoHttpAdapter adapter =
        new JusoHttpAdapter(
            props, new FakeIntegrationCredentials().secret(CONFM, "db-key"), Clock.systemUTC());

    assertThat(adapter.confmKey()).contains("db-key");
  }
}
