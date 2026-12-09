package com.kovil.user.internal;

import java.time.Instant;
import java.util.UUID;

/** Admin member search row. Contacts stay encrypted until a member is masked for display. */
public record MemberRow(
    long id,
    UUID publicId,
    String displayName,
    byte[] emailEnc,
    byte[] phoneEnc,
    String status,
    Instant createdAt) {}
