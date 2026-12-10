package com.kovil.system.live;

import java.util.Map;
import tools.jackson.databind.JsonNode;

/**
 * Body of GET /v1/config/public. {@code version} is the settings epoch the body was built at.
 * {@code turnstileSiteKey} is the public Cloudflare Turnstile site key (null when unset; the secret
 * stays server side).
 */
public record PublicConfigDoc(
    long version,
    Map<String, JsonNode> settings,
    Map<String, Boolean> flags,
    String turnstileSiteKey) {}
