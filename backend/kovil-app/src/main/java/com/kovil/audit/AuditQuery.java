package com.kovil.audit;

import java.time.Instant;
import java.util.UUID;

/** Filters for the audit log; cursorSeq is the seq of the last row on the previous page. */
public record AuditQuery(
    UUID actorPublicId,
    String action,
    String targetType,
    Instant from,
    Instant to,
    Long cursorSeq) {}
