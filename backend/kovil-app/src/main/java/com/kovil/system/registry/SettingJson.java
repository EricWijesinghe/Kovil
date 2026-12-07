package com.kovil.system.registry;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** JSON helpers shared by the registry and the settings write path. */
public final class SettingJson {

  /** The stored form of a reset: the key falls back to env seed or compiled default. */
  public static final JsonNode NULL = parse("null");

  private SettingJson() {}

  public static JsonNode parse(String json) {
    return JsonMapper.shared().readTree(json);
  }

  public static JsonNode of(Object value) {
    return JsonMapper.shared().valueToTree(value);
  }

  /** True when the node carries a value (not a reset, not missing). */
  public static boolean isSet(JsonNode node) {
    return node != null && !node.isNull() && !node.isMissingNode();
  }
}
