package com.kovil.system.registry;

import tools.jackson.databind.JsonNode;

/**
 * Effective value of a setting and where it came from: stored row, env seed, or compiled default.
 */
public record ResolvedSetting(String key, JsonNode value, Source source) {

  public enum Source {
    DB,
    ENV,
    DEFAULT
  }
}
