package com.kovil.system;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** One row of feature_flag (V44). Empty target lists mean "everyone". */
public record FeatureFlag(
    String key,
    boolean enabled,
    int rolloutPct,
    List<String> targetRoles,
    List<String> targetLocales,
    boolean killSwitch,
    Instant updatedAt,
    UUID updatedBy) {}
