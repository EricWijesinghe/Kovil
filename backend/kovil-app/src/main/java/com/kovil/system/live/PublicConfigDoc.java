package com.kovil.system.live;

import java.util.Map;
import tools.jackson.databind.JsonNode;

/** Body of GET /v1/config/public. {@code version} is the settings epoch the body was built at. */
public record PublicConfigDoc(
    long version, Map<String, JsonNode> settings, Map<String, Boolean> flags) {}
