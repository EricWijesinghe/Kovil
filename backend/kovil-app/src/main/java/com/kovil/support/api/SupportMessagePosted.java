package com.kovil.support.api;

import java.time.Instant;
import java.util.UUID;

/**
 * A message was posted on a ticket. The notify module turns it into a push or SMS to the recipient.
 * Published only when a recipient exists: the requester for a staff reply, the assignee for a
 * customer reply.
 */
public record SupportMessagePosted(
    UUID ticketId, long recipientUserId, SupportAuthorSide authorSide, Instant postedAt) {}
