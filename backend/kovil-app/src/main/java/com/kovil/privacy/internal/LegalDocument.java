package com.kovil.privacy.internal;

import java.time.Instant;
import java.util.UUID;

/** One version of a legal or privacy document. Immutable once published. */
public record LegalDocument(
    UUID id,
    String kind,
    String version,
    String title,
    String body,
    boolean required,
    Instant effectiveAt) {}
