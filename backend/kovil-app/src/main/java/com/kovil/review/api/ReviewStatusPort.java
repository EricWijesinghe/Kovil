package com.kovil.review.api;

import java.util.UUID;

/**
 * Whether a user already reviewed a product. Implemented by the review module over its own tables.
 */
public interface ReviewStatusPort {

  /** True when the user has any review row for the product (one review per user per product). */
  boolean hasReviewed(long userId, UUID productPublicId);
}
