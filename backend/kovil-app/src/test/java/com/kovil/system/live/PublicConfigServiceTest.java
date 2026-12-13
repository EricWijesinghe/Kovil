package com.kovil.system.live;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.system.FeatureFlagService;
import com.kovil.system.Setting;
import com.kovil.system.SettingsService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class PublicConfigServiceTest {

  private final SettingsService settings = mock(SettingsService.class);
  private final FeatureFlagService flags = mock(FeatureFlagService.class);
  private final com.kovil.integration.FakeIntegrationCredentials credentials =
      new com.kovil.integration.FakeIntegrationCredentials();
  private final InMemoryEpochStore store = new InMemoryEpochStore();
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC);
  private final PublicConfigService service =
      new PublicConfigService(settings, flags, store, clock, "0x4AAA-site-key", credentials);

  @Test
  void unchangedEpochReusesCachedSnapshot() {
    when(settings.list()).thenReturn(List.of(setting("home.heroMessage", "\"hi\"")));

    PublicConfigService.Snapshot first = service.snapshot(LiveAudience.CUSTOMER);
    PublicConfigService.Snapshot second = service.snapshot(LiveAudience.CUSTOMER);

    assertThat(second).isSameAs(first);
  }

  @Test
  void bumpChangesVersionEtagAndValue() {
    when(settings.list()).thenReturn(List.of(setting("home.heroMessage", "\"hi\"")));
    PublicConfigService.Snapshot before = service.snapshot(LiveAudience.CUSTOMER);

    when(settings.list()).thenReturn(List.of(setting("home.heroMessage", "\"new\"")));
    store.bump("home.heroMessage");
    PublicConfigService.Snapshot after = service.snapshot(LiveAudience.CUSTOMER);

    assertThat(after.version()).isEqualTo(1);
    assertThat(after.etag()).isNotEqualTo(before.etag());
    assertThat(after.doc().settings().get("home.heroMessage").asString()).isEqualTo("new");
  }

  @Test
  void customerDocExcludesConsoleOnlyKeys() {
    when(settings.list())
        .thenReturn(
            List.of(setting("refund.staffLimitKrw", "50000"), setting("signup.enabled", "true")));

    PublicConfigDoc customer = service.snapshot(LiveAudience.CUSTOMER).doc();
    PublicConfigDoc console = service.snapshot(LiveAudience.CONSOLE).doc();

    assertThat(customer.settings()).containsOnlyKeys("signup.enabled");
    assertThat(console.settings()).containsOnlyKeys("refund.staffLimitKrw", "signup.enabled");
  }

  @Test
  void turnstileSiteKeyIsPublishedToEveryAudience() {
    when(settings.list()).thenReturn(List.of());

    assertThat(service.snapshot(LiveAudience.CUSTOMER).doc().turnstileSiteKey())
        .isEqualTo("0x4AAA-site-key");
    assertThat(service.snapshot(LiveAudience.CONSOLE).doc().turnstileSiteKey())
        .isEqualTo("0x4AAA-site-key");
  }

  @Test
  void blankTurnstileSiteKeyIsNull() {
    when(settings.list()).thenReturn(List.of());
    PublicConfigService blank =
        new PublicConfigService(settings, flags, store, clock, " ", credentials);

    assertThat(blank.snapshot(LiveAudience.CUSTOMER).doc().turnstileSiteKey()).isNull();
  }

  @Test
  void consoleSiteKeyWinsOverEnv() {
    when(settings.list()).thenReturn(List.of());
    credentials.text(PublicConfigService.TURNSTILE_SITE_KEY, "0x4CONSOLE");

    assertThat(service.snapshot(LiveAudience.CUSTOMER).doc().turnstileSiteKey())
        .isEqualTo("0x4CONSOLE");
  }

  @Test
  void parseRejectsUnknownAudience() {
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> LiveAudience.parse("admin"))
        .isInstanceOf(com.kovil.shared.error.ProblemException.class);
  }

  private static Setting setting(String key, String json) {
    JsonNode value = JsonMapper.shared().readTree(json);
    return new Setting(key, value, false, Instant.parse("2026-12-01T00:00:00Z"), null);
  }
}
