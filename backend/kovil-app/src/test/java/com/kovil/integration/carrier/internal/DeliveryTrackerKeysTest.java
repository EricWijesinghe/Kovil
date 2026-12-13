package com.kovil.integration.carrier.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.integration.FakeIntegrationCredentials;
import org.junit.jupiter.api.Test;

class DeliveryTrackerKeysTest {

  private static DeliveryTrackerProperties env(String id, String secret) {
    return new DeliveryTrackerProperties(null, id, secret, null);
  }

  @Test
  void consoleValuesWinOverEnv() {
    var credentials =
        new FakeIntegrationCredentials()
            .text(DeliveryTrackerKeys.CLIENT_ID, "console-id")
            .secret(DeliveryTrackerKeys.CLIENT_SECRET, "console-secret");

    var keys = new DeliveryTrackerKeys(env("env-id", "env-secret"), credentials);

    assertThat(keys.configured()).isTrue();
    assertThat(keys.authHeader()).isEqualTo("TRACKQL-API-KEY console-id:console-secret");
  }

  @Test
  void envIsTheFallbackWhenConsoleIsEmpty() {
    var keys =
        new DeliveryTrackerKeys(env("env-id", "env-secret"), new FakeIntegrationCredentials());

    assertThat(keys.authHeader()).isEqualTo("TRACKQL-API-KEY env-id:env-secret");
  }

  @Test
  void missingHalfOrDisabledVendorIsNotConfigured() {
    var halfSet =
        new DeliveryTrackerKeys(
            env("", ""),
            new FakeIntegrationCredentials().text(DeliveryTrackerKeys.CLIENT_ID, "id"));
    var disabled =
        new DeliveryTrackerKeys(
            env("env-id", "env-secret"),
            new FakeIntegrationCredentials().disable(DeliveryTrackerKeys.VENDOR));

    assertThat(halfSet.configured()).isFalse();
    assertThat(disabled.configured()).isFalse();
  }
}
