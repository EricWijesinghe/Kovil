package com.kovil.system.live;

import com.kovil.shared.web.StrongEtag;
import com.kovil.system.FeatureFlagService;
import com.kovil.system.Setting;
import com.kovil.system.SettingsService;
import com.kovil.system.api.IntegrationCredentials;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Builds the public document per audience. A cached copy is reused while the epoch is unchanged and
 * younger than 30 s; a bump on any instance invalidates it on the next request here.
 */
@Service
public class PublicConfigService {

  static final Duration TTL = Duration.ofSeconds(30);
  static final String TURNSTILE_SITE_KEY = "integrations.turnstile.site_key";

  /** A built document with its strong ETag (SHA-256 of the JSON body, truncated). */
  public record Snapshot(PublicConfigDoc doc, String etag, long version, Instant builtAt) {}

  private final SettingsService settings;
  private final FeatureFlagService flags;
  private final EpochStore store;
  private final Clock clock;
  private final String envTurnstileSiteKey;
  private final IntegrationCredentials credentials;
  private final Map<LiveAudience, Snapshot> cache = new ConcurrentHashMap<>();

  PublicConfigService(
      SettingsService settings,
      FeatureFlagService flags,
      EpochStore store,
      Clock clock,
      @Value("${kovil.turnstile.site-key:}") String turnstileSiteKey,
      IntegrationCredentials credentials) {
    this.envTurnstileSiteKey =
        turnstileSiteKey == null || turnstileSiteKey.isBlank() ? null : turnstileSiteKey.trim();
    this.credentials = credentials;
    this.settings = settings;
    this.flags = flags;
    this.store = store;
    this.clock = clock;
  }

  public Snapshot snapshot(LiveAudience audience) {
    long version = store.read().version();
    Snapshot cached = cache.get(audience);
    if (cached != null && cached.version() == version && fresh(cached)) {
      return cached;
    }
    Snapshot built = build(audience, version);
    cache.put(audience, built);
    return built;
  }

  private boolean fresh(Snapshot snapshot) {
    return snapshot.builtAt().plus(TTL).isAfter(clock.instant());
  }

  private Snapshot build(LiveAudience audience, long version) {
    Map<String, JsonNode> values = new TreeMap<>();
    for (Setting setting : settings.list()) {
      if (audience.settingKeys().contains(setting.key())) {
        values.put(setting.key(), setting.value());
      }
    }
    Map<String, Boolean> flagValues = new TreeMap<>();
    for (String key : audience.flagKeys()) {
      flags.find(key).ifPresent(flag -> flagValues.put(key, flag.enabled()));
    }
    PublicConfigDoc doc = new PublicConfigDoc(version, values, flagValues, turnstileSiteKey());
    String json = JsonMapper.shared().writeValueAsString(doc);
    return new Snapshot(doc, etagOf(json), version, clock.instant());
  }

  /** Public site key: developer console first, env second. Never the secret. */
  public String turnstileSiteKey() {
    return credentials.text(TURNSTILE_SITE_KEY).orElse(envTurnstileSiteKey);
  }

  private static String etagOf(String json) {
    return StrongEtag.ofJson(json);
  }
}
