package com.kovil.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.system.Setting;
import com.kovil.system.SettingsService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class SecuritySettingsTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Test
  void missingKeysUseDefaults() {
    SecuritySettings settings = with();
    assertThat(settings.sessionIdleMinutes()).isEqualTo(SecuritySettings.IDLE_DEFAULT);
    assertThat(settings.passwordMinLen()).isEqualTo(SecuritySettings.PASSWORD_DEFAULT);
    assertThat(settings.mfaRequiredAdmin()).isTrue();
    assertThat(settings.consolePermits("10.0.0.1")).isTrue();
  }

  @Test
  void outOfRangeOrMistypedFallsBackToDefault() {
    SecuritySettings settings =
        with(
            row(SecuritySettings.PASSWORD_MIN_LEN, "3"),
            row(SecuritySettings.RATE_API_PER_MIN, "\"fast\""));
    assertThat(settings.passwordMinLen()).isEqualTo(SecuritySettings.PASSWORD_DEFAULT);
    assertThat(settings.rateLimitApiPerMin()).isEqualTo(SecuritySettings.API_RATE_DEFAULT);
  }

  @Test
  void validStoredValuesWin() {
    SecuritySettings settings =
        with(
            row(SecuritySettings.SESSION_IDLE_MINUTES, "30"),
            row(SecuritySettings.MFA_REQUIRED_ADMIN, "false"));
    assertThat(settings.sessionIdleMinutes()).isEqualTo(30);
    assertThat(settings.mfaRequiredAdmin()).isFalse();
  }

  @Test
  void consoleAllowlistGatesByCidr() {
    SecuritySettings settings =
        with(row(SecuritySettings.IP_ALLOWLIST_CONSOLE, "[\"10.0.0.0/8\"]"));
    assertThat(settings.consolePermits("10.9.9.9")).isTrue();
    assertThat(settings.consolePermits("203.0.113.5")).isFalse();
  }

  private static SecuritySettings with(Setting... rows) {
    SettingsService service = mock(SettingsService.class);
    when(service.list()).thenReturn(List.of(rows));
    return new SecuritySettings(service);
  }

  private static Setting row(String key, String json) {
    JsonNode value = JSON.readTree(json);
    return new Setting(key, value, true, Instant.EPOCH, null);
  }
}
