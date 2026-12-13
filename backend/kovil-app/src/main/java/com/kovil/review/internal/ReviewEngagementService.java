package com.kovil.review.internal;

import com.kovil.review.api.ReviewDtos.ReportRequest;
import com.kovil.review.api.ReviewDtos.ReviewStatus;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import java.time.Duration;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Helpful votes (one per user) and abuse reports (one per reporter). Own content is refused. */
@Service
public class ReviewEngagementService {

  static final RateRule VOTE_RULE = new RateRule("review.vote", 60, Duration.ofMinutes(1));
  static final RateRule REPORT_RULE = new RateRule("review.report", 10, Duration.ofHours(1));

  private final ReviewRepository reviews;
  private final ReviewEngagementRepository engagement;
  private final RateLimiter rateLimiter;
  private final ReviewHoldService holds;

  ReviewEngagementService(
      ReviewRepository reviews,
      ReviewEngagementRepository engagement,
      RateLimiter rateLimiter,
      ReviewHoldService holds) {
    this.reviews = reviews;
    this.engagement = engagement;
    this.rateLimiter = rateLimiter;
    this.holds = holds;
  }

  /** Locks the review row so the vote insert and the counter bump commit together. */
  @Transactional
  public void vote(long userId, UUID reviewPublicId) {
    rateLimiter.consume(String.valueOf(userId), VOTE_RULE);
    ReviewRow row = publishedForUpdate(reviewPublicId);
    if (row.userId() == userId) {
      throw ReviewErrors.ownContent();
    }
    if (engagement.insertVote(row.id(), userId)) {
      reviews.adjustHelpful(row.id(), 1);
    }
  }

  @Transactional
  public void unvote(long userId, UUID reviewPublicId) {
    ReviewRow row = reviews.lockByPublicId(reviewPublicId).orElseThrow(ReviewErrors::notFound);
    if (engagement.deleteVote(row.id(), userId)) {
      reviews.adjustHelpful(row.id(), -1);
    }
  }

  /** A new report hides the review for up to 30 days (see ReviewHoldService). */
  @Transactional
  public void report(long userId, UUID reviewPublicId, ReportRequest request) {
    rateLimiter.consume(String.valueOf(userId), REPORT_RULE);
    ReviewRow row = reviews.findByPublicId(reviewPublicId).orElseThrow(ReviewErrors::notFound);
    if (row.status() != ReviewStatus.PUBLISHED) {
      throw ReviewErrors.notFound();
    }
    if (row.userId() == userId) {
      throw ReviewErrors.ownContent();
    }
    if (!engagement.insertReport(Ids.newUuidV7(), row.id(), userId, request)) {
      throw ReviewErrors.alreadyReported();
    }
    holds.startHold(row.id());
  }

  private ReviewRow publishedForUpdate(UUID reviewPublicId) {
    ReviewRow row = reviews.lockByPublicId(reviewPublicId).orElseThrow(ReviewErrors::notFound);
    if (row.status() != ReviewStatus.PUBLISHED) {
      throw ReviewErrors.notFound();
    }
    return row;
  }
}
