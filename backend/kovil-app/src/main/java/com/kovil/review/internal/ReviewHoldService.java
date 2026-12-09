package com.kovil.review.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.review.api.ReviewDtos.ReportAction;
import com.kovil.review.api.ReviewDtos.ReportStatus;
import com.kovil.review.api.ReviewDtos.ReviewStatus;
import com.kovil.review.api.ReviewEvents;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Report holds. A report hides a published review for up to 30 days. The author may appeal once.
 * Staff decide every open report on the review at once: remove (points clawed back) or restore. A
 * hold nobody decides in time ends in a restore.
 */
@Service
public class ReviewHoldService {

  static final Duration HOLD = Duration.ofDays(30);
  private static final String HOLD_NOTE = "Temporarily hidden after a report";
  private static final String REMOVED_NOTE = "Removed after report review";
  private static final String MODERATED = "REVIEW_MODERATED";
  private static final String REPORT_RESOLVED = "REVIEW_REPORT_RESOLVED";

  private final ReviewRepository reviews;
  private final ReviewStatsRepository stats;
  private final ReviewEngagementRepository engagement;
  private final AuditWriter audit;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  ReviewHoldService(
      ReviewRepository reviews,
      ReviewStatsRepository stats,
      ReviewEngagementRepository engagement,
      AuditWriter audit,
      ApplicationEventPublisher events,
      Clock clock) {
    this.reviews = reviews;
    this.stats = stats;
    this.engagement = engagement;
    this.audit = audit;
    this.events = events;
    this.clock = clock;
  }

  /** The first report hides a published review. Reports on a review already held change nothing. */
  @Transactional
  public void startHold(long reviewId) {
    ReviewRow row = reviews.lockById(reviewId).orElseThrow(ReviewErrors::notFound);
    if (row.status() == ReviewStatus.PUBLISHED) {
      move(row, ReviewStatus.HIDDEN, HOLD_NOTE, clock.instant().plus(HOLD));
    }
  }

  /** Staff decision on every open report of the review. */
  @Transactional
  public void decide(Actor actor, long reviewId, ReportAction action) {
    ReviewRow row = reviews.lockById(reviewId).orElseThrow(ReviewErrors::notFound);
    if (engagement.lockOpenForReview(reviewId).isEmpty()) {
      throw ReviewErrors.reportResolved();
    }
    settle(actor, row, action == ReportAction.UPHOLD);
  }

  /** System restore once the hold has run out. Returns false when there is nothing due. */
  @Transactional
  public boolean expire(long reviewId) {
    ReviewRow row = reviews.lockById(reviewId).orElse(null);
    if (row == null || row.holdUntil() == null || row.holdUntil().isAfter(clock.instant())) {
      return false;
    }
    engagement.lockOpenForReview(reviewId);
    settle(null, row, false);
    return true;
  }

  /** Author appeal while the hold runs. One per review. */
  @Transactional
  public void appeal(long userId, UUID reviewPublicId, String body) {
    ReviewRow row = reviews.lockOwned(reviewPublicId, userId).orElseThrow(ReviewErrors::notFound);
    if (row.status() != ReviewStatus.HIDDEN || row.holdUntil() == null) {
      throw ReviewErrors.notAppealable();
    }
    if (!engagement.insertAppeal(Ids.newUuidV7(), row.id(), userId, body)) {
      throw ReviewErrors.alreadyAppealed();
    }
  }

  private void settle(Actor actor, ReviewRow row, boolean remove) {
    ReviewRow after = row;
    if (remove) {
      after = move(row, ReviewStatus.HIDDEN, REMOVED_NOTE, null);
      events.publishEvent(
          new ReviewEvents.ReviewClawedBack(row.userId(), row.orderId(), row.productId()));
    } else if (row.holdUntil() != null) {
      after = move(row, ReviewStatus.PUBLISHED, null, null);
    }
    ReportStatus outcome = remove ? ReportStatus.UPHELD : ReportStatus.DISMISSED;
    engagement.resolveOpenForReview(row.id(), outcome, actor == null ? null : actor.userId());
    audit(actor, MODERATED, row.publicId(), row.status(), after.status());
    audit(actor, REPORT_RESOLVED, row.publicId(), ReportStatus.OPEN, outcome);
  }

  /** Moves the aggregates by the status delta, so a hidden review stops counting at once. */
  private ReviewRow move(ReviewRow row, ReviewStatus status, String note, Instant holdUntil) {
    reviews.updateHold(row.id(), status, note, holdUntil);
    ReviewRow after = reviews.findById(row.id()).orElseThrow();
    stats.move(row.productId(), ReviewStats.of(row), ReviewStats.of(after));
    return after;
  }

  private void audit(Actor actor, String action, UUID target, Object before, Object after) {
    audit.append(
        new AuditEvent(
            actor == null ? null : actor.userId(),
            actor == null ? null : actor.highestRole().orElse(null),
            action,
            "review",
            target.toString(),
            null,
            "{\"status\":\"" + before + "\"}",
            "{\"status\":\"" + after + "\"}"));
  }
}
