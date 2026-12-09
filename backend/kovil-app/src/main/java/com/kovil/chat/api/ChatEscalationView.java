package com.kovil.chat.api;

import java.time.Instant;
import java.util.UUID;

/** One row of the admin escalation queue: a thread whose seller reply clock breached. */
public record ChatEscalationView(
    UUID threadId,
    long buyerId,
    long sellerId,
    Instant replyDueAt,
    Instant delayedAt,
    Instant lastMessageAt,
    /**
     * Seller profile public id, the key for the seller detail and phone reveal (null if no
     * profile).
     */
    UUID sellerPublicId) {}
