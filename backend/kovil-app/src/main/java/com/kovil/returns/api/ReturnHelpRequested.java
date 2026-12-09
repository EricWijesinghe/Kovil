package com.kovil.returns.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Buyer asked Kovil to join a rejected claim. Chat escalates the buyer-seller thread to the admin
 * queue.
 */
public record ReturnHelpRequested(
    UUID returnId, long buyerId, long sellerId, Instant requestedAt) {}
