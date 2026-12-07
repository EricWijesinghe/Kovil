package com.kovil.trust.internal;

import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustDtos.SubjectType;
import java.time.Instant;
import java.util.UUID;

/** Input for one sanction. Product sanctions carry the seller as subjectUserId. */
record NewSanction(
    SubjectType subjectType,
    long subjectUserId,
    Long productId,
    SanctionKind kind,
    String reason,
    UUID reportId,
    UUID takedownId,
    Instant expiresAt) {}
