package com.kovil.review.internal;

import com.kovil.review.api.ReviewDtos.FitFeedback;
import com.kovil.review.api.ReviewDtos.ReviewStatus;

/**
 * A review's contribution to its product aggregates. Writes move aggregates by the delta between
 * the before and after contributions, so they never recount the whole product.
 */
record ReviewStats(long count, long ratingSum, long fitSmall, long fitTrueToSize, long fitLarge) {

  static final ReviewStats NONE = new ReviewStats(0, 0, 0, 0, 0);

  /** Only PUBLISHED reviews count. */
  static ReviewStats contribution(ReviewStatus status, int rating, FitFeedback fit) {
    if (status != ReviewStatus.PUBLISHED) {
      return NONE;
    }
    return new ReviewStats(
        1,
        rating,
        fit == FitFeedback.SMALL ? 1 : 0,
        fit == FitFeedback.TRUE_TO_SIZE ? 1 : 0,
        fit == FitFeedback.LARGE ? 1 : 0);
  }

  static ReviewStats of(ReviewRow row) {
    return contribution(row.status(), row.rating(), row.fit());
  }

  ReviewStats minus(ReviewStats other) {
    return new ReviewStats(
        count - other.count,
        ratingSum - other.ratingSum,
        fitSmall - other.fitSmall,
        fitTrueToSize - other.fitTrueToSize,
        fitLarge - other.fitLarge);
  }

  boolean isZero() {
    return equals(NONE);
  }
}
