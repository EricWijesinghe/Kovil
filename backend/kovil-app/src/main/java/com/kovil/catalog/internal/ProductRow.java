package com.kovil.catalog.internal;

import java.time.Instant;
import java.util.UUID;

/** Core product columns. Variants, size chart and images are loaded separately. */
record ProductRow(
    long id,
    UUID publicId,
    long sellerUserId,
    long categoryId,
    ProductStatus status,
    String title,
    String description,
    String brand,
    String fit,
    String originCountry,
    long priceKrw,
    Long compareAtKrw,
    long version,
    String reviewNote,
    String sourceLocale,
    Instant submittedAt,
    Instant updatedAt,
    String takedownReason,
    String modelInfo,
    Instant createdAt,
    Instant takenDownAt) {}
