package com.kovil.settlement.api;

import java.time.Instant;

/**
 * Published with the versioned commission change; notify tells the affected sellers. {@code
 * categoryId} null means every category.
 */
public record CommissionChanged(Long categoryId, int rateBp, Instant effectiveFrom) {}
