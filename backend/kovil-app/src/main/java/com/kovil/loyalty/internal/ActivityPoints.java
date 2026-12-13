package com.kovil.loyalty.internal;

import com.kovil.system.api.ReviewPointsRule;
import com.kovil.system.api.SettingValues;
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
  private final PointsPolicyStore policy;
  private final SettingValues settings;
  private final Clock clock;

  ActivityPoints(
      LoyaltyLedger ledger,
      LoyaltyLedgerRepository ledgerRepo,
      LoyaltyQueryRepository queries,
      PointsPolicyStore policy,
      SettingValues settings,
      Clock clock) {
    this.ledger = ledger;
    this.ledgerRepo = ledgerRepo;
    this.queries = queries;
    this.policy = policy;
    this.settings = settings;
    this.clock = clock;
  }

  /** A share of the paid amount, capped (관-02); see {@link ReviewPointsRule}. */
  @Transactional
  public boolean earnReview(ReviewEarn earn) {
    long points =
        ReviewPointsRule.from(settings).points(earn.paidKrw(), earn.withPhoto(), earn.bodyLength());
    return points > 0
        && ledger.earn(
            earn.userId(),
            LoyaltyLedger.EARN_REVIEW,
            reviewKey(earn.orderId(), earn.productId()),
            points);
  }

  /** One published review as loyalty sees it. */
  record ReviewEarn(
      long userId, UUID orderId, long productId, boolean withPhoto, int bodyLength, long paidKrw) {}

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

  /** An upheld report takes the review's earn back, with no window. Same key as a reclaim. */
  @Transactional
  public boolean clawbackReview(long userId, UUID orderId, long productId) {
    String key = reviewKey(orderId, productId);
    return queries
        .earnedJournal(userId, LoyaltyLedger.EARN_REVIEW, key)
        .map(earned -> ledger.reverseEarned(userId, "reclaim:" + key, earned.points()))
        .orElse(false);
  }

  /** Staff hid the OOTD post: the earn comes back whenever it was made (spec 2.14). */
  @Transactional
  public boolean reclaimOotdHiddenByAdmin(long userId, UUID postId) {
    String key = ootdKey(postId);
    return queries
        .earnedJournal(userId, LoyaltyLedger.EARN_OOTD, key)
        .map(earned -> ledger.reverseEarned(userId, "reclaim:" + key, earned.points()))
        .orElse(false);
  }

  private boolean reclaimWithin(long userId, String kind, String key, Instant now) {
    return queries
        .earnedJournal(userId, kind, key)
        .filter(
            earned -> {
              Instant end =
                  earned.createdAt().plus(Duration.ofDays(policy.current().reclaimWindowDays()));
              return !now.isAfter(end);
            })
        .map(earned -> ledger.reverseEarned(userId, "reclaim:" + key, earned.points()))
        .orElse(false);
  }

  /** Daily comment cap counts comments earned today in KST; the advisory lock serialises it. */
  @Transactional
  public boolean earnComment(long userId, long commentId) {
    ledgerRepo.lockActivity(userId);
    PointsPolicy p = policy.current();
    Instant dayStart = LoyaltyPolicy.kstDayStart(clock.instant());
    if (queries.journalCountSince(userId, LoyaltyLedger.EARN_COMMENT, dayStart)
        >= p.commentDailyMax()) {
      return false;
    }
    return ledger.earn(
        userId, LoyaltyLedger.EARN_COMMENT, "comment:" + commentId, p.commentPoints());
  }

  /** Comments that earned points today in KST, for the daily limit notice. */
  long commentsEarnedToday(long userId) {
    return queries.journalCountSince(
        userId, LoyaltyLedger.EARN_COMMENT, LoyaltyPolicy.kstDayStart(clock.instant()));
  }

  @Transactional
  public boolean earnOotd(long userId, UUID postId) {
    return ledger.earn(
        userId, LoyaltyLedger.EARN_OOTD, ootdKey(postId), policy.current().ootdPoints());
  }

  static String reviewKey(UUID orderId, long productId) {
    return "review:" + orderId + ":" + productId;
  }

  static String ootdKey(UUID postId) {
    return "ootd:" + postId;
  }
}
