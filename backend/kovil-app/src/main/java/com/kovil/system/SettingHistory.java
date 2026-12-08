package com.kovil.system;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** One append-only version of a setting. {@code oldValue} is null for the first version. */
public record SettingHistory(
    String key,
    int version,
    JsonNode oldValue,
    JsonNode newValue,
    Long actorId,
    String actorRole,
    String reason,
    UUID changeRequestId,
    Instant createdAt) {}
