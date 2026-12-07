package com.kovil.system.registry;

import com.kovil.system.registry.ResolvedSetting.Source;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Single source of truth for setting specs and the resolution chain: stored row, then env seed
 * ({@code kovil.settings.<key>}, env var form {@code KOVIL_SETTINGS_<KEY>}), then compiled default.
 */
@Component
public class SettingRegistry {

  private static final Logger LOG = LoggerFactory.getLogger(SettingRegistry.class);
  public static final String ENV_PREFIX = "kovil.settings.";

  private final Map<String, SettingSpec> specs;
  private final Environment environment;
  private final Set<String> warned = ConcurrentHashMap.newKeySet();

  @Autowired
  public SettingRegistry(Environment environment) {
    this(SettingCatalog.ALL, environment);
  }

  /** Builds the registry. A catalog entry whose default fails its own rules is a startup error. */
  public SettingRegistry(List<SettingSpec> list, Environment environment) {
    Map<String, SettingSpec> map = new LinkedHashMap<>();
    for (SettingSpec spec : list) {
      if (map.putIfAbsent(spec.key(), spec) != null) {
        throw new IllegalStateException("duplicate setting spec " + spec.key());
      }
      if (spec.type() != SettingSpec.Type.SECRET_REF) {
        SettingValidator.validate(spec, spec.defaultValue());
      }
    }
    this.specs = Map.copyOf(map);
    this.environment = environment;
  }

  public Optional<SettingSpec> spec(String key) {
    return Optional.ofNullable(specs.get(key));
  }

  public Collection<SettingSpec> all() {
    return specs.values();
  }

  public boolean isValid(SettingSpec spec, JsonNode value) {
    try {
      SettingValidator.validate(spec, value);
      return true;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  /**
   * Effective value for a key. An invalid stored value is logged once and ignored; it never throws,
   * so one bad row cannot break a read path.
   */
  public ResolvedSetting resolve(String key, JsonNode stored) {
    SettingSpec spec =
        spec(key).orElseThrow(() -> new IllegalArgumentException("unknown setting " + key));
    if (SettingJson.isSet(stored)) {
      if (isValid(spec, stored)) {
        return new ResolvedSetting(key, stored, Source.DB);
      }
      warnOnce(key, "stored value fails validation, falling back");
    }
    JsonNode fromEnv = fromEnvironment(spec);
    if (fromEnv != null) {
      return new ResolvedSetting(key, fromEnv, Source.ENV);
    }
    return new ResolvedSetting(key, spec.defaultValue(), Source.DEFAULT);
  }

  private JsonNode fromEnvironment(SettingSpec spec) {
    String raw = environment.getProperty(ENV_PREFIX + spec.key());
    if (raw == null || raw.isBlank()) {
      return null;
    }
    JsonNode parsed = parseEnv(spec, raw);
    if (isValid(spec, parsed)) {
      return parsed;
    }
    warnOnce(spec.key(), "env seed fails validation, using default");
    return null;
  }

  /** Text-typed settings take the raw string; everything else is read as JSON, else as text. */
  private static JsonNode parseEnv(SettingSpec spec, String raw) {
    boolean textual = spec.type() == SettingSpec.Type.TEXT || spec.type() == SettingSpec.Type.ENUM;
    if (textual) {
      return SettingJson.of(raw);
    }
    try {
      return JsonMapper.shared().readTree(raw);
    } catch (RuntimeException e) {
      return SettingJson.of(raw);
    }
  }

  private void warnOnce(String key, String reason) {
    if (warned.add(key)) {
      LOG.warn("setting {}: {}", key, reason);
    }
  }
}
