package com.kovil.security;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.kovil.system.Setting;
import com.kovil.system.SettingsService;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Typed reads of the security.* settings. A missing, mistyped or out-of-range stored value logs a
 * warning and falls back to the compiled default, so a bad row never breaks login. shortcut: 30 s
 * cache with no write-invalidation, a change lands within 30 s; upgrade to the settings_epoch check
 * when multi-instance propagation lands.
 */
@Component
public class SecuritySettings {

  public static final String MFA_REQUIRED_ADMIN = "security.mfa_required_admin";
  public static final String SESSION_IDLE_MINUTES = "security.session_idle_minutes";
  public static final String SESSION_MAX_HOURS = "security.session_max_hours";
  public static final String IP_ALLOWLIST_CONSOLE = "security.ip_allowlist_console";
  public static final String RATE_AUTH_PER_MIN = "security.rate_limit.auth_per_min";
  public static final String RATE_API_PER_MIN = "security.rate_limit.api_per_min";
  public static final String PASSWORD_MIN_LEN = "security.password_min_len";

  private static final Logger LOG = LoggerFactory.getLogger(SecuritySettings.class);
  private static final Duration TTL = Duration.ofSeconds(30);
  private static final String ALL = "all";
  private static final String PREFIX = "security.";

  static final int IDLE_MIN = 5;
  static final int IDLE_MAX = 43_200;
  static final int IDLE_DEFAULT = 60;
  static final int MAX_HOURS_MIN = 1;
  static final int MAX_HOURS_MAX = 720;
  static final int MAX_HOURS_DEFAULT = 168;
  static final int AUTH_RATE_MIN = 5;
  static final int AUTH_RATE_MAX = 200;
  static final int AUTH_RATE_DEFAULT = 20;
  static final int API_RATE_MIN = 30;
  static final int API_RATE_MAX = 2000;
  static final int API_RATE_DEFAULT = 300;
  static final int PASSWORD_MIN = 8;
  static final int PASSWORD_MAX = 64;
  static final int PASSWORD_DEFAULT = 10;

  private final LoadingCache<String, Map<String, JsonNode>> cache;

  public SecuritySettings(SettingsService settings) {
    this.cache =
        Caffeine.newBuilder()
            .expireAfterWrite(TTL)
            .maximumSize(1)
            .build(k -> load(settings.list()));
  }

  public boolean mfaRequiredAdmin() {
    JsonNode v = stored(MFA_REQUIRED_ADMIN);
    if (v == null) {
      return true;
    }
    if (!v.isBoolean()) {
      LOG.warn("security setting {} mistyped, using default true", MFA_REQUIRED_ADMIN);
      return true;
    }
    return v.booleanValue();
  }

  public int sessionIdleMinutes() {
    return bounded(SESSION_IDLE_MINUTES, IDLE_MIN, IDLE_MAX, IDLE_DEFAULT);
  }

  public int sessionMaxHours() {
    return bounded(SESSION_MAX_HOURS, MAX_HOURS_MIN, MAX_HOURS_MAX, MAX_HOURS_DEFAULT);
  }

  public int rateLimitAuthPerMin() {
    return bounded(RATE_AUTH_PER_MIN, AUTH_RATE_MIN, AUTH_RATE_MAX, AUTH_RATE_DEFAULT);
  }

  public int rateLimitApiPerMin() {
    return bounded(RATE_API_PER_MIN, API_RATE_MIN, API_RATE_MAX, API_RATE_DEFAULT);
  }

  public int passwordMinLen() {
    return bounded(PASSWORD_MIN_LEN, PASSWORD_MIN, PASSWORD_MAX, PASSWORD_DEFAULT);
  }

  /** Console allowlist CIDRs. Empty means open to every IP. */
  public List<String> ipAllowlistConsole() {
    JsonNode v = stored(IP_ALLOWLIST_CONSOLE);
    if (v == null || !v.isArray()) {
      return List.of();
    }
    List<String> out = new ArrayList<>();
    for (JsonNode item : v) {
      if (item.isString()) {
        out.add(item.asString());
      }
    }
    return out;
  }

  /** Consumer check for console requests: open list, or the IP falls in a listed CIDR. */
  public boolean consolePermits(String ip) {
    List<String> cidrs = ipAllowlistConsole();
    return cidrs.isEmpty() || CidrMatcher.anyContains(cidrs, ip);
  }

  private int bounded(String key, int min, int max, int fallback) {
    JsonNode v = stored(key);
    if (v == null) {
      return fallback;
    }
    if (!v.isIntegralNumber() || v.intValue() < min || v.intValue() > max) {
      LOG.warn("security setting {} out of range, using default {}", key, fallback);
      return fallback;
    }
    return v.intValue();
  }

  private JsonNode stored(String key) {
    return cache.get(ALL).get(key);
  }

  private static Map<String, JsonNode> load(List<Setting> rows) {
    return rows.stream()
        .filter(s -> s.key().startsWith(PREFIX) && s.value() != null)
        .collect(Collectors.toUnmodifiableMap(Setting::key, Setting::value));
  }
}
