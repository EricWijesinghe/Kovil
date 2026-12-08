package com.kovil.system;

import com.kovil.system.registry.ResolvedSetting;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import com.kovil.system.registry.SettingValidator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Validates requested values and diffs them against locked rows. Pure apart from reads. */
@Component
class SettingChangePlanner {

  private final SettingRegistry registry;

  SettingChangePlanner(SettingRegistry registry) {
    this.registry = registry;
  }

  /**
   * Plans every entry. A null or JSON-null value is a reset. Entries that would not change the
   * effective value are dropped. Throws IllegalArgumentException on any invalid entry.
   */
  List<SettingChange> plan(Map<String, JsonNode> changes, Map<String, Setting> locked) {
    List<SettingChange> out = new ArrayList<>();
    for (Map.Entry<String, JsonNode> entry : new TreeMap<>(changes).entrySet()) {
      SettingChange change = planOne(entry.getKey(), entry.getValue(), locked);
      if (change != null) {
        out.add(change);
      }
    }
    return out;
  }

  private SettingChange planOne(String key, JsonNode requested, Map<String, Setting> locked) {
    SettingSpec spec =
        registry
            .spec(key)
            .orElseThrow(() -> new IllegalArgumentException(key + ": unknown setting"));
    if (spec.readOnly()) {
      throw new IllegalArgumentException(key + ": read-only");
    }
    JsonNode value = SettingJson.isSet(requested) ? requested : null;
    if (value != null) {
      SettingValidator.validate(spec, value);
    }
    JsonNode stored = storedOf(key, locked);
    JsonNode oldEffective = registry.resolve(key, stored).value();
    JsonNode newEffective = registry.resolve(key, value).value();
    if (oldEffective.equals(newEffective)) {
      return null;
    }
    return new SettingChange(
        spec,
        stored,
        value == null ? SettingJson.NULL : value,
        oldEffective,
        newEffective,
        CriticalGuard.forcesChangeRequest(spec, newEffective),
        CriticalGuard.movesDangerously(spec, oldEffective, newEffective));
  }

  private static JsonNode storedOf(String key, Map<String, Setting> locked) {
    Setting row = locked.get(key);
    if (row == null) {
      throw new IllegalStateException(key + ": row not locked");
    }
    return row.value();
  }

  /** Effective value by key for a post-save view: planned values win, else the locked row. */
  ResolvedSetting effective(
      String key, Map<String, JsonNode> planned, Map<String, Setting> locked) {
    JsonNode stored = planned.containsKey(key) ? planned.get(key) : storedOf(key, locked);
    return registry.resolve(key, stored);
  }
}
