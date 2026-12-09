package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.system.api.IntegrationCredentials;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class KakaoLoginServiceTest {

  @Test
  void dormantWhenDisabledEvenWithCredentialsStored() {
    KakaoLoginService service = service(false, "cid", "secret");

    assertThat(service.clientId()).isEmpty();
  }

  @Test
  void dormantWhenSecretMissing() {
    KakaoLoginService service = service(true, "cid", null);

    assertThat(service.clientId()).isEmpty();
  }

  @Test
  void exposesPublicClientIdOnlyWhenFullyConfigured() {
    KakaoLoginService service = service(true, "cid", "secret");

    assertThat(service.clientId()).contains("cid");
  }

  private static KakaoLoginService service(boolean enabled, String clientId, String secret) {
    IntegrationCredentials credentials =
        new IntegrationCredentials() {
          @Override
          public boolean enabled(String vendor) {
            return enabled;
          }

          @Override
          public Optional<String> secret(String key) {
            return Optional.ofNullable(secret);
          }

          @Override
          public Optional<String> text(String key) {
            return Optional.ofNullable(clientId);
          }

          @Override
          public Optional<String> alimtalkTemplate(String language, String templateKey) {
            return Optional.empty();
          }
        };
    return new KakaoLoginService(credentials, null, null, null, null);
  }
}
