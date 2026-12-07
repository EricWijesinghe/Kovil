package com.kovil.priceprotect.internal;

import java.util.UUID;

/** A paid line inside the claim window, with its current catalog price. */
record ClaimableLine(
    UUID lineId, long paidUnitPrice, long currentUnitPrice, int qty, boolean claimed) {}
