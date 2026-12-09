package com.kovil.settlement.api;

import java.time.Instant;

/** Published with the versioned payment fee change; notify tells every live seller. */
public record PaymentFeeChanged(String method, int rateBp, Instant effectiveFrom) {}
