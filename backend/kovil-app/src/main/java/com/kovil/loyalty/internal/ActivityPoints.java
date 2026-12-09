package com.kovil.loyalty.internal;

import com.kovil.system.SettingsService;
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

  static final String RATE_KEY = "benefits.points.ratePercent";
  static final String MAX_KEY = "benefits.points.max";
  static final String FLOOR_KEY = "benefits.points.textOnlyBelowKrw";

  private final LoyaltyLedger ledger;
  private final LoyaltyLedgerRepository ledgerRepo;
  private final LoyaltyQueryRepository queries;
  private final LoyaltyPointsProperties props;
  private final Clock clock;
  private final SettingsService settings;

  ActivityPoints(
      LoyaltyLedger ledger,
      LoyaltyLedgerRepository ledgerRepo,
      LoyaltyQueryRepository queries,
      LoyaltyPointsProperties props,
      Clock clock,
      SettingsService settings) {
    this.ledger = ledger;
    this.ledgerRepo = ledgerRepo;
    this.queries = queries;
    this.props = props;
    this.clock = clock;
    this.settings = settings;
  }

  /**
   * Review points are a share of the order's paid amount, read from benefits.points.* on each earn.
   */
  @Transactional
  public boolean earnReview(long userId, UUID orderId, long productId, boolean withPhoto, int len) {
    long paid =
        queries.orderFact(orderId).map(LoyaltyQueryRepository.OrderFact::amountKrw).orElse(0L);
    long points = reviewRule().points(paid, withPhoto, len >= props.reviewMinChars());
    return points > 0
        && ledger.earn(userId, LoyaltyLedger.EARN_REVIEW, reviewKey(orderId, productId), points);
  }

  ReviewPointsRule reviewRule() {
    return new ReviewPointsRule(
        settings.resolveLong(RATE_KEY),
        settings.resolveLong(MAX_KEY),
        settings.resolveLong(FLOOR_KEY));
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
        .map(earned -> ledger.reverseEarned(userId, reversalKey(key), earned.points()))
        .orElse(false);
  }

  /** An upheld report takes the review's earn back, with no window. Same key as a reclaim. */
  @Transactional
  public boolean clawbackReview(long userId, UUID orderId, long productId) {
    String key = reviewKey(orderId, productId);
    return queries
        .earnedJournal(userId, LoyaltyLedger.EARN_REVIEW, key)
        .map(earned -> ledger.reverseEarned(userId, reversalKey(key), earned.points()))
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

  @Transactional
  public boolean earnOotd(long userId, UUID postId) {
    return ledger.earn(userId, LoyaltyLedger.EARN_OOTD, ootdKey(postId), props.ootdPoints());
  }

  static String reviewKey(UUID orderId, long productId) {
    return "review:" + orderId + ":" + productId;
  }

  private static String reversalKey(String key) {
    return "reclaim:" + key;
  }

  static String ootdKey(UUID postId) {
    return "ootd:" + postId;
  }
}
