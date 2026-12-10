package com.kovil.review.internal;

import com.kovil.review.api.ReviewEvents;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Synchronous, so the flag is set inside the publisher's transaction before the review is read
 * back.
 */
@Component
class ReviewRewardListener {

  private final ReviewRepository reviews;

  ReviewRewardListener(ReviewRepository reviews) {
    this.reviews = reviews;
  }

  @EventListener
  void onReviewRewarded(ReviewEvents.ReviewRewarded event) {
    reviews.markPointsRewarded(event.userId(), event.orderId(), event.productId());
  }
}
