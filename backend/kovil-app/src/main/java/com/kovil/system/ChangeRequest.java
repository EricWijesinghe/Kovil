package com.kovil.system;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Critical-setting change, applicable after a 24 h cooldown (ADR-019). */
public record ChangeRequest(
    UUID id,
    String settingKey,
    JsonNode proposedValue,
    String status,
    Instant requestedAt,
    Instant applicableAt,
    Instant appliedAt) {}
