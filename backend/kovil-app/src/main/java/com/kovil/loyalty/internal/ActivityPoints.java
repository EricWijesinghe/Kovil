package com.kovil.loyalty.internal;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Activity earns (review, OOTD, comment) and the 30-day reclaim. Every grant goes through the
 * ledger's (user, kind, sourceKey) key, so a replay posts nothing.
 */
@Service
class ActivityPoints {

  private final LoyaltyLedger ledger;
  private final LoyaltyLedgerRepository ledgerRepo;
  private final LoyaltyQueryRepository queries;
  private final LoyaltyPointsProperties props;
  private final Clock clock;

  ActivityPoints(
      LoyaltyLedger ledger,
      LoyaltyLedgerRepository ledgerRepo,
      LoyaltyQueryRepository queries,
      LoyaltyPointsProperties props,
      Clock clock) {
    this.ledger = ledger;
    this.ledgerRepo = ledgerRepo;
    this.queries = queries;
    this.props = props;
    this.clock = clock;
  }

  /** Photo reviews earn the photo rate; text reviews need the minimum length. */
  @Transactional
  public boolean earnReview(long userId, UUID orderId, long productId, boolean withPhoto, int len) {
    long points = reviewPoints(withPhoto, len);
    return points > 0
        && ledger.earn(userId, LoyaltyLedger.EARN_REVIEW, reviewKey(orderId, productId), points);
  }

  long reviewPoints(boolean withPhoto, int bodyLength) {
    PointPolicy policy = ledgerRepo.policy();
    if (withPhoto) {
      return policy.reviewPhotoPoints();
    }
    return bodyLength >= props.reviewMinChars() ? policy.reviewTextPoints() : 0L;
  }

  /** Claws back the review's earn when deleted within the window; later deletes keep the points. */
  @Transactional
  public boolean reclaimReview(long userId, UUID orderId, long productId, Instant now) {
    return reclaimWithin(userId, LoyaltyLedger.EARN_REVIEW, reviewKey(orderId, productId), now);
  }

  /**
   * An OOTD post removed (deleted or auto-hidden) within the window gives its points back (C-66).
   */
  @Transactional
  public boolean reclaimOotd(long userId, UUID postId, Instant now) {
    return reclaimWithin(userId, LoyaltyLedger.EARN_OOTD, ootdKey(postId), now);
  }

  private boolean reclaimWithin(long userId, String kind, String key, Instant now) {
    return queries
        .earnedJournal(userId, kind, key)
        .filter(
            earned -> {
              Instant end = earned.createdAt().plus(Duration.ofDays(props.reclaimWindowDays()));
              return !now.isAfter(end);
            })
        .map(earned -> ledger.reverseEarned(userId, "reclaim:" + key, earned.points()))
        .orElse(false);
  }

  /** Daily comment cap counts comments earned today in KST; the advisory lock serialises it. */
  @Transactional
  public boolean earnComment(long userId, long commentId) {
    ledgerRepo.lockActivity(userId);
    Instant dayStart = LoyaltyPolicy.kstDayStart(clock.instant());
    PointPolicy policy = ledgerRepo.policy();
    if (queries.journalCountSince(userId, LoyaltyLedger.EARN_COMMENT, dayStart)
        >= policy.commentDailyMax()) {
      return false;
    }
    return ledger.earn(
        userId, LoyaltyLedger.EARN_COMMENT, "comment:" + commentId, policy.commentPoints());
  }

  @Transactional
<<<<<<< HEAD
  public boolean earnOotd(long userId, long postId) {
    return ledger.earn(
        userId, LoyaltyLedger.EARN_OOTD, ootdKey(postId), ledgerRepo.policy().ootdPoints());
  }

  /**
   * Claws back the OOTD earn of a post that was hidden or deleted. Replays post nothing, and a post
   * that never earned has nothing to claw back.
   */
  @Transactional
  public boolean reclaimPost(long userId, long postId) {
    return queries
        .earnedJournal(userId, LoyaltyLedger.EARN_OOTD, ootdKey(postId))
        .map(earned -> ledger.reverseEarned(userId, "reclaim:" + ootdKey(postId), earned.points()))
        .orElse(false);
  }

  static String ootdKey(long postId) {
    return "ootd:" + postId;
=======
  public boolean earnOotd(long userId, UUID postId) {
    return ledger.earn(userId, LoyaltyLedger.EARN_OOTD, ootdKey(postId), props.ootdPoints());
>>>>>>> origin/main
  }

  static String reviewKey(UUID orderId, long productId) {
    return "review:" + orderId + ":" + productId;
  }

  static String ootdKey(UUID postId) {
    return "ootd:" + postId;
  }
}
