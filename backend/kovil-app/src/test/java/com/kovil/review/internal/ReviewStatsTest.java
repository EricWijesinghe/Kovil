package com.kovil.review.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.review.api.ReviewDtos.FitFeedback;
import com.kovil.review.api.ReviewDtos.ReviewStatus;
import org.junit.jupiter.api.Test;

class ReviewStatsTest {

  @Test
  void hiddenReviewContributesNothing() {
    assertThat(ReviewStats.contribution(ReviewStatus.HIDDEN, 5, FitFeedback.LARGE))
        .isEqualTo(ReviewStats.NONE);
  }

  @Test
  void publishedReviewCountsRatingAndFit() {
    ReviewStats stats = ReviewStats.contribution(ReviewStatus.PUBLISHED, 4, FitFeedback.SMALL);

    assertThat(stats).isEqualTo(new ReviewStats(1, 4, 1, 0, 0));
  }

  @Test
  void missingFitCountsNoBucket() {
    assertThat(ReviewStats.contribution(ReviewStatus.PUBLISHED, 3, null))
        .isEqualTo(new ReviewStats(1, 3, 0, 0, 0));
  }

  @Test
  void hidingMovesAggregatesByTheNegatedContribution() {
    ReviewStats before = ReviewStats.contribution(ReviewStatus.PUBLISHED, 2, FitFeedback.LARGE);
    ReviewStats after = ReviewStats.contribution(ReviewStatus.HIDDEN, 2, FitFeedback.LARGE);

    assertThat(after.minus(before)).isEqualTo(new ReviewStats(-1, -2, 0, 0, -1));
  }

  @Test
  void editWithoutChangeLeavesZeroDelta() {
    ReviewStats same =
        ReviewStats.contribution(ReviewStatus.PUBLISHED, 5, FitFeedback.TRUE_TO_SIZE);

    assertThat(same.minus(same).isZero()).isTrue();
  }
}
