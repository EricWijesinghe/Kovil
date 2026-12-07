package com.kovil.system;

import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Stored-row write request: JSON null for {@code newStored} is a reset. */
public record SettingWrite(
    String key,
    String group,
    JsonNode oldStored,
    JsonNode newStored,
    String reason,
    UUID changeRequestId) {}
