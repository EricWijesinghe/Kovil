package com.kovil.review.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Restores held reviews whose 30-day hold ran out. One review's failure does not block the rest.
 */
@Component
class ReviewHoldExpiryJob {

  private static final Logger LOG = LoggerFactory.getLogger(ReviewHoldExpiryJob.class);
  private static final int BATCH = 100;

  private final ReviewRepository reviews;
  private final ReviewHoldService holds;
  private final Clock clock;

  ReviewHoldExpiryJob(ReviewRepository reviews, ReviewHoldService holds, Clock clock) {
    this.reviews = reviews;
    this.holds = holds;
    this.clock = clock;
  }

  @HeartbeatJob("review-hold-expiry")
  @Scheduled(fixedDelayString = "${kovil.review.hold-expiry-interval:PT1H}")
  public int expireDue() {
    List<Long> due = reviews.expiredHoldIds(clock.instant(), BATCH);
    due.forEach(this::expireIsolated);
    return due.size();
  }

  private void expireIsolated(long reviewId) {
    try {
      holds.expire(reviewId);
    } catch (RuntimeException ex) {
      LOG.error("review hold expiry failed for review {}", reviewId, ex);
    }
  }
}
