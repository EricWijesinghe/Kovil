package com.kovil.system.live;

import com.kovil.system.FeatureFlagService;
import com.kovil.system.Setting;
import com.kovil.system.SettingsService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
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

  /** A built document with its strong ETag (SHA-256 of the JSON body, truncated). */
  public record Snapshot(PublicConfigDoc doc, String etag, long version, Instant builtAt) {}

  private final SettingsService settings;
  private final FeatureFlagService flags;
  private final EpochStore store;
  private final Clock clock;
  private final Map<LiveAudience, Snapshot> cache = new ConcurrentHashMap<>();

  PublicConfigService(
      SettingsService settings, FeatureFlagService flags, EpochStore store, Clock clock) {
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
    PublicConfigDoc doc = new PublicConfigDoc(version, values, flagValues);
    String json = JsonMapper.shared().writeValueAsString(doc);
    return new Snapshot(doc, etagOf(json), version, clock.instant());
  }

  private static String etagOf(String json) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(json.getBytes(StandardCharsets.UTF_8));
      return "\"" + HexFormat.of().formatHex(digest, 0, 12) + "\"";
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }
}
