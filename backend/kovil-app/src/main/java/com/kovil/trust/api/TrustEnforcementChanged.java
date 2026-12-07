package com.kovil.trust.api;

import java.time.Instant;
import java.util.UUID;

/**
 * A sanction was issued or lifted. Consumers re-read {@link TrustStatus} rather than trusting the
 * payload alone. {@code productPublicId} is null for account-level sanctions.
 */
public record TrustEnforcementChanged(
    long subjectUserId, SanctionKind kind, UUID productPublicId, boolean active, Instant at) {}
