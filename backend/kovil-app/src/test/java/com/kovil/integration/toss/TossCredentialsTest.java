package com.kovil.integration.toss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.integration.FakeIntegrationCredentials;
import org.junit.jupiter.api.Test;

/** Control center first, env fallback second, dormant when neither is set. */
class TossCredentialsTest {

  private static final String STORED = "test_sk_stored1234";
  private static final String ENV = "test_sk_env5678";

  @Test
  void secretKey_unsetEverywhere_isEmpty() {
    assertThat(tossCredentials(new FakeIntegrationCredentials(), "").secretKey()).isEmpty();
  }

  @Test
  void secretKey_storedValueWinsOverEnv() {
    FakeIntegrationCredentials creds =
        new FakeIntegrationCredentials().secret(TossCredentials.SECRET_KEY, STORED);

    assertThat(tossCredentials(creds, ENV).secretKey()).contains(STORED);
  }

  @Test
  void secretKey_fallsBackToEnvWhenNothingStored() {
    assertThat(tossCredentials(new FakeIntegrationCredentials(), ENV).secretKey()).contains(ENV);
  }

  @Test
  void secretKey_storedLiveKeyInTestMode_isRefused() {
    FakeIntegrationCredentials creds =
        new FakeIntegrationCredentials().secret(TossCredentials.SECRET_KEY, "live_sk_abcd");

    assertThatThrownBy(() -> tossCredentials(creds, "").secretKey())
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Toss key does not match mode");
  }

  @Test
  void enabled_reflectsTheVendorToggle() {
    FakeIntegrationCredentials creds = new FakeIntegrationCredentials().disable("toss");

    assertThat(tossCredentials(creds, ENV).enabled()).isFalse();
  }

  private static TossCredentials tossCredentials(FakeIntegrationCredentials creds, String env) {
    TossProperties props = new TossProperties(null, env, "", null, null);
    return new TossCredentials(creds, props);
  }
}
