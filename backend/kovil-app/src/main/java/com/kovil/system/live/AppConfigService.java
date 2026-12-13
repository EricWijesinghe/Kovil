package com.kovil.system.live;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.MediaView;
import com.kovil.shared.web.StrongEtag;
import com.kovil.system.FeatureFlag;
import com.kovil.system.FeatureFlagService;
import com.kovil.system.SettingsService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Builds the public app-config document. One cached copy is reused while the settings epoch is
 * unchanged and younger than 30 s (flag edits are picked up by the TTL). Only allow-listed keys are
 * read, so no other setting can leak through this endpoint.
 */
@Service
public class AppConfigService {

  static final Duration TTL = Duration.ofSeconds(30);
  static final String CLIENT_FLAG_PREFIX = "client.";
  private static final int FULL_ROLLOUT = 100;
  private static final List<String> SOCIAL =
      List.of("instagram", "youtube", "tiktok", "x", "facebook", "kakao_channel", "blog");
  private static final List<String> PLATFORMS = List.of("ios", "android", "web");

  /** A built document with its strong ETag. */
  public record Snapshot(AppConfigDoc doc, String etag, long version, Instant builtAt) {}

  private final SettingsService settings;
  private final FeatureFlagService flags;
  private final MediaApi media;
  private final PublicConfigService publicConfig;
  private final EpochStore store;
  private final Clock clock;
  private volatile Snapshot cached;

  AppConfigService(
      SettingsService settings,
      FeatureFlagService flags,
      MediaApi media,
      PublicConfigService publicConfig,
      EpochStore store,
      Clock clock) {
    this.settings = settings;
    this.flags = flags;
    this.media = media;
    this.publicConfig = publicConfig;
    this.store = store;
    this.clock = clock;
  }

  public Snapshot snapshot() {
    long version = store.read().version();
    Snapshot hit = cached;
    if (hit != null
        && hit.version() == version
        && hit.builtAt().plus(TTL).isAfter(clock.instant())) {
      return hit;
    }
    Snapshot built = build(version);
    cached = built;
    return built;
  }

  private Snapshot build(long version) {
    AppConfigDoc doc =
        new AppConfigDoc(
            version,
            Optional.ofNullable(text("store.name")).orElse("KOVIL"),
            logo(),
            new AppConfigDoc.Colors(text("brand.primary_color"), text("brand.action_color")),
            social(),
            new AppConfigDoc.Stores(text("app.store.ios_url"), text("app.store.android_url")),
            new AppConfigDoc.Support(
                text("store.support_email"),
                text("store.support_phone"),
                text("store.support_hours"),
                text("store.support_kakao_url")),
            new AppConfigDoc.Legal(
                text("legal.terms_url"),
                text("legal.privacy_url"),
                text("legal.seller_terms_url"),
                text("legal.company_name"),
                text("legal.ceo_name"),
                text("legal.business_reg_no"),
                text("legal.mail_order_no"),
                text("legal.address")),
            features(),
            publicConfig.turnstileSiteKey(),
            versions());
    String json = JsonMapper.shared().writeValueAsString(doc);
    return new Snapshot(doc, StrongEtag.ofJson(json), version, clock.instant());
  }

  /** Custom logo only when the id names a ready, approved BRAND asset; else the locked default. */
  private AppConfigDoc.Logo logo() {
    String raw = text("brand.logo_asset_id");
    if (raw == null) {
      return new AppConfigDoc.Logo(null, false);
    }
    UUID id;
    try {
      id = UUID.fromString(raw);
    } catch (IllegalArgumentException e) {
      return new AppConfigDoc.Logo(null, false);
    }
    return media.publicViews(List.of(id)).stream()
        .filter(v -> v.purpose() == MediaPurpose.BRAND)
        .map(MediaView::largeUrl)
        .filter(url -> url != null && !url.isBlank())
        .findFirst()
        .map(url -> new AppConfigDoc.Logo(url, true))
        .orElse(new AppConfigDoc.Logo(null, false));
  }

  private Map<String, String> social() {
    Map<String, String> links = new LinkedHashMap<>();
    for (String name : SOCIAL) {
      String url = text("brand.social." + name);
      if (url != null) {
        links.put(name, url);
      }
    }
    return links;
  }

  /**
   * Only {@code client.*} flags reach anonymous clients, and only as on/off: on means enabled, no
   * kill switch, full rollout and no role or locale targeting (those need a signed-in evaluation).
   */
  private Map<String, Boolean> features() {
    Map<String, Boolean> out = new TreeMap<>();
    for (FeatureFlag flag : flags.list()) {
      if (flag.key().startsWith(CLIENT_FLAG_PREFIX)) {
        out.put(flag.key(), fullyOn(flag));
      }
    }
    return out;
  }

  static boolean fullyOn(FeatureFlag flag) {
    return flag.enabled()
        && !flag.killSwitch()
        && flag.rolloutPct() >= FULL_ROLLOUT
        && flag.targetRoles().isEmpty()
        && flag.targetLocales().isEmpty();
  }

  private AppConfigDoc.Versions versions() {
    Map<String, String> min = new LinkedHashMap<>();
    Map<String, String> latest = new LinkedHashMap<>();
    for (String platform : PLATFORMS) {
      min.put(platform, text("app.min_version.customer_" + platform));
      latest.put(platform, text("app.latest_version.customer_" + platform));
    }
    return new AppConfigDoc.Versions(min, latest, text("app.force_update_mode"));
  }

  private String text(String key) {
    String value = settings.resolve(key).value().asString("");
    return value.isBlank() ? null : value.strip();
  }
}
