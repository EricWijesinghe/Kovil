package com.kovil.system;

import java.util.Map;
import tools.jackson.databind.JsonNode;

/**
 * A save request: changed values by key (null or JSON null resets), a reason, and a preview flag.
 */
public record SettingSave(Map<String, JsonNode> changes, String reason, boolean dryRun) {}
