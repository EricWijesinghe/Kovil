package com.kovil.loyalty.internal;

import com.kovil.review.api.ReviewPurchasePort;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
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
  private final ReviewPurchasePort purchases;

  ActivityPoints(
      LoyaltyLedger ledger,
      LoyaltyLedgerRepository ledgerRepo,
      LoyaltyQueryRepository queries,
      LoyaltyPointsProperties props,
      Clock clock,
      ReviewPurchasePort purchases) {
    this.ledger = ledger;
    this.ledgerRepo = ledgerRepo;
    this.queries = queries;
    this.props = props;
    this.clock = clock;
    this.purchases = purchases;
  }

  /** Photo reviews earn the photo rate; text reviews need the minimum length. */
  @Transactional
  public boolean earnReview(long userId, UUID orderId, long productId, boolean withPhoto, int len) {
    long points = reviewPoints(withPhoto, len);
    return points > 0
        && ledger.earn(userId, LoyaltyLedger.EARN_REVIEW, reviewKey(orderId, productId), points);
  }

  long reviewPoints(boolean withPhoto, int bodyLength) {
    if (withPhoto) {
      return props.reviewPhotoPoints();
    }
    return bodyLength >= props.reviewMinChars() ? props.reviewTextPoints() : 0L;
  }

  /** Claws back the review's earn when deleted within the window; later deletes keep the points. */
  @Transactional
  public boolean reclaimReview(long userId, UUID orderId, long productId, Instant now) {
    String key = reviewKey(orderId, productId);
    return queries
        .earnedJournal(userId, LoyaltyLedger.EARN_REVIEW, key)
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
    if (queries.journalCountSince(userId, LoyaltyLedger.EARN_COMMENT, dayStart)
        >= props.commentDailyMax()) {
      return false;
    }
    return ledger.earn(
        userId, LoyaltyLedger.EARN_COMMENT, "comment:" + commentId, props.commentPoints());
  }

  /**
   * One reward per (member, product), and only for a verified purchase. shortcut: keyed per
   * product, not per order item, so a repeat purchase earns no second OOTD reward.
   */
  @Transactional
  public long earnOotd(long userId, Collection<UUID> productIds) {
    long granted = 0L;
    for (UUID productId : productIds) {
      if (purchases.findDeliveredPurchase(userId, productId).isPresent()
          && ledger.earn(
              userId, LoyaltyLedger.EARN_OOTD, "ootd:" + productId, props.ootdPoints())) {
        granted += props.ootdPoints();
      }
    }
    return granted;
  }

  static String reviewKey(UUID orderId, long productId) {
    return "review:" + orderId + ":" + productId;
  }
}
