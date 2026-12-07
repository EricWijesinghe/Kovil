package com.kovil.seller.internal;

import java.time.Instant;
import java.util.UUID;

record ApplicationRow(
    long id,
    UUID publicId,
    SellerApplicationStatus status,
    String reviewNote,
    Instant submittedAt,
    Instant updatedAt,
    SellerFields fields) {}
