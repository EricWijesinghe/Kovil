package com.kovil.system.live;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.MediaView;
import com.kovil.system.FeatureFlag;
import com.kovil.system.FeatureFlagService;
import com.kovil.system.SettingsService;
import com.kovil.system.registry.ResolvedSetting;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.JsonNode;

class AppConfigServiceTest {

  private final SettingRegistry registry = new SettingRegistry(new MockEnvironment());
  private final SettingsService settings = mock(SettingsService.class);
  private final FeatureFlagService flags = mock(FeatureFlagService.class);
  private final MediaApi media = mock(MediaApi.class);
  private final PublicConfigService publicConfig = mock(PublicConfigService.class);
  private final InMemoryEpochStore store = new InMemoryEpochStore();
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-13T00:00:00Z"), ZoneOffset.UTC);
  private final Map<String, JsonNode> stored = new HashMap<>();
  private final AppConfigService service =
      new AppConfigService(settings, flags, media, publicConfig, store, clock);

  @BeforeEach
  void resolveFromMap() {
    when(settings.resolve(anyString()))
        .thenAnswer(
            inv -> {
              String key = inv.getArgument(0);
              JsonNode value =
                  stored.getOrDefault(key, registry.spec(key).orElseThrow().defaultValue());
              return new ResolvedSetting(key, value, ResolvedSetting.Source.DB);
            });
    when(flags.list()).thenReturn(List.of());
  }

  @Test
  void defaultsUseTheLockedLogoAndKovilName() {
    AppConfigDoc doc = service.snapshot().doc();

    assertThat(doc.appName()).isEqualTo("KOVIL");
    assertThat(doc.logo().url()).isNull();
    assertThat(doc.logo().custom()).isFalse();
    assertThat(doc.colors().primary()).isEqualTo("#111111");
    assertThat(doc.colors().action()).isEqualTo("#FF3E8A");
    assertThat(doc.social()).isEmpty();
    assertThat(doc.legal().termsUrl()).isNull();
  }

  @Test
  void brandingValuesAreServedAndBlanksDropped() {
    stored.put("store.name", SettingJson.of("코빌"));
    stored.put("brand.social.instagram", SettingJson.of("https://instagram.com/kovil"));
    stored.put("brand.social.youtube", SettingJson.of(""));
    stored.put("app.store.ios_url", SettingJson.of("https://apps.apple.com/app/id1"));
    stored.put("legal.privacy_url", SettingJson.of("https://kovil.example/privacy"));
    stored.put("store.support_email", SettingJson.of("help@kovil.example"));

    AppConfigDoc doc = service.snapshot().doc();

    assertThat(doc.appName()).isEqualTo("코빌");
    assertThat(doc.social()).containsOnly(Map.entry("instagram", "https://instagram.com/kovil"));
    assertThat(doc.stores().ios()).isEqualTo("https://apps.apple.com/app/id1");
    assertThat(doc.stores().android()).isNull();
    assertThat(doc.legal().privacyUrl()).isEqualTo("https://kovil.example/privacy");
    assertThat(doc.support().email()).isEqualTo("help@kovil.example");
  }

  @Test
  void customLogoNeedsAReadyBrandAsset() {
    UUID brand = UUID.randomUUID();
    stored.put("brand.logo_asset_id", SettingJson.of(brand.toString()));
    when(media.publicViews(List.of(brand)))
        .thenReturn(List.of(new MediaView(brand, MediaPurpose.BRAND, "t", "m", "https://cdn/l")));

    AppConfigDoc doc = service.snapshot().doc();

    assertThat(doc.logo().url()).isEqualTo("https://cdn/l");
    assertThat(doc.logo().custom()).isTrue();
  }

  @Test
  void aNonBrandAssetFallsBackToTheLockedLogo() {
    UUID product = UUID.randomUUID();
    stored.put("brand.logo_asset_id", SettingJson.of(product.toString()));
    when(media.publicViews(List.of(product)))
        .thenReturn(
            List.of(new MediaView(product, MediaPurpose.PRODUCT, "t", "m", "https://cdn/p")));

    assertThat(service.snapshot().doc().logo().custom()).isFalse();
  }

  @Test
  void garbageAssetIdFallsBackToTheLockedLogo() {
    stored.put("brand.logo_asset_id", SettingJson.of("not-a-uuid"));

    assertThat(service.snapshot().doc().logo().url()).isNull();
  }

  @Test
  void onlyClientFlagsArePublishedAndOnlyWhenFullyOn() {
    when(flags.list())
        .thenReturn(
            List.of(
                flag("client.community_tab", true, 100, List.of(), false),
                flag("client.ootd", true, 50, List.of(), false),
                flag("client.chat", true, 100, List.of("SELLER"), false),
                flag("client.survey", true, 100, List.of(), true),
                flag("kill.payments", true, 100, List.of(), false)));

    Map<String, Boolean> features = service.snapshot().doc().features();

    assertThat(features)
        .containsOnly(
            Map.entry("client.community_tab", true),
            Map.entry("client.ootd", false),
            Map.entry("client.chat", false),
            Map.entry("client.survey", false));
  }

  @Test
  void snapshotIsReusedUntilTheEpochMoves() {
    AppConfigService.Snapshot first = service.snapshot();
    assertThat(service.snapshot()).isSameAs(first);

    stored.put("store.name", SettingJson.of("NEW"));
    store.bump("store.name");

    AppConfigService.Snapshot second = service.snapshot();
    assertThat(second.etag()).isNotEqualTo(first.etag());
    assertThat(second.doc().appName()).isEqualTo("NEW");
  }

  @Test
  void turnstileSiteKeyComesFromThePublicConfig() {
    when(publicConfig.turnstileSiteKey()).thenReturn("0x4SITE");

    assertThat(service.snapshot().doc().turnstileSiteKey()).isEqualTo("0x4SITE");
  }

  private static FeatureFlag flag(
      String key, boolean on, int pct, List<String> roles, boolean kill) {
    return new FeatureFlag(key, on, pct, roles, List.of(), kill, Instant.EPOCH, null);
  }
}
