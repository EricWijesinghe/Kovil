package com.kovil.settlement.internal;

import java.time.Instant;
import java.util.UUID;

/** A payout with its seller resolved to the public id. sellerId is the internal user id. */
record PayoutRow(
    UUID id,
    long sellerId,
    UUID sellerPublicId,
    long amountKrw,
    String status,
    long proposedBy,
    Long approvedBy,
    Instant proposedAt,
    Instant decidedAt) {}
