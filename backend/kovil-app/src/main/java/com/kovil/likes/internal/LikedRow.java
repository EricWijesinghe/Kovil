package com.kovil.likes.internal;

import java.time.Instant;
import java.util.UUID;

/** A wishlist row with its keyset position ({@code likeId}). */
record LikedRow(
    long likeId,
    UUID productId,
    String title,
    long priceKrw,
    String status,
    long likeCount,
    Instant likedAt,
    Long compareAtKrw,
    String thumbnailUrl,
    boolean soldOut) {}
