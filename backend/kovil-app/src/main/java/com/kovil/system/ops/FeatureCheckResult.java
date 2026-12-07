package com.kovil.system.ops;

import java.time.Instant;

/** Outcome of one self-test run, as recorded in feature_check. */
public record FeatureCheckResult(String key, boolean ok, Instant ranAt) {}
