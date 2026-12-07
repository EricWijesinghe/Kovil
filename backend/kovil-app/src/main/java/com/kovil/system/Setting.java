package com.kovil.system;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** A row of system_settings. {@code updatedBy} is the editor's public UUID, null when seeded. */
public record Setting(
    String key, JsonNode value, boolean critical, Instant updatedAt, UUID updatedBy) {}
