package com.kovil.trust.api;

import java.util.UUID;

/**
 * Upheld product report: catalog takes the product down with the coded reason in the same
 * transaction, so the seller gets the same notice as a staff takedown. {@code reason} is a catalog
 * TakedownReason name, validated by the catalog listener.
 */
public record ProductTakedownRequested(
    UUID productPublicId, long reviewerId, String reason, String memo) {}
