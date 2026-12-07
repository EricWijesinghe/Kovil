package com.kovil.system.ops;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.kovil.system.Setting;
import com.kovil.system.SettingsService;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Reads ops settings with a short cache. Maintenance must take effect fast, so the TTL is 5 s
 * instead of the 30 s used for feature flags. Writers call {@link #invalidate()}.
 */
@Component
public class OpsSettingsReader {

  static final Duration TTL = Duration.ofSeconds(5);
  private static final String SINGLE = "ops";

  private final SettingsService settings;
  private final LoadingCache<String, OpsSettings> cache;

  public OpsSettingsReader(SettingsService settings) {
    this.settings = settings;
    this.cache = Caffeine.newBuilder().expireAfterWrite(TTL).build(k -> load());
  }

  public OpsSettings current() {
    return cache.get(SINGLE);
  }

  public void invalidate() {
    cache.invalidateAll();
  }

  private OpsSettings load() {
    Map<String, JsonNode> values =
        settings.list().stream().collect(Collectors.toMap(Setting::key, Setting::value));
    return OpsSettings.from(values);
  }
}
