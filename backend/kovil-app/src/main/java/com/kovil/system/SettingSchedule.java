package com.kovil.system;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** A future-dated setting change. Status is PENDING, APPLIED, CANCELLED or FAILED. */
public record SettingSchedule(
    UUID id,
    String key,
    JsonNode value,
    Instant applyAt,
    long createdBy,
    String status,
    Instant appliedAt,
    UUID changeRequestId,
    String failureReason,
    Instant createdAt) {}
