package com.kovil.loyalty.internal;

import com.kovil.system.BenefitKeys;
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

  private final LoyaltyLedger ledger;
  private final LoyaltyLedgerRepository ledgerRepo;
  private final LoyaltyQueryRepository queries;
  private final LoyaltyPointsProperties props;
  private final SettingsService settings;
  private final Clock clock;

  ActivityPoints(
      LoyaltyLedger ledger,
      LoyaltyLedgerRepository ledgerRepo,
      LoyaltyQueryRepository queries,
      LoyaltyPointsProperties props,
      SettingsService settings,
      Clock clock) {
    this.ledger = ledger;
    this.ledgerRepo = ledgerRepo;
    this.queries = queries;
    this.props = props;
    this.settings = settings;
    this.clock = clock;
  }

  @Transactional
  public boolean earnReview(long userId, UUID orderId, long productId, boolean withPhoto, int len) {
    long points = reviewPoints(orderId, withPhoto, len);
    return points > 0
        && ledger.earn(userId, LoyaltyLedger.EARN_REVIEW, reviewKey(orderId, productId), points);
  }

  /**
   * Review points: the order's paid amount times the policy rate, capped at the policy maximum.
   * Text reviews need the minimum length; photo reviews earn only from the text-only threshold up.
   */
  long reviewPoints(UUID orderId, boolean withPhoto, int bodyLength) {
    if (!withPhoto && bodyLength < props.reviewMinChars()) {
      return 0L;
    }
    long amount =
        queries.orderFact(orderId).map(LoyaltyQueryRepository.OrderFact::amountKrw).orElse(0L);
    if (withPhoto && amount < settings.resolveLong(BenefitKeys.POINTS_TEXT_ONLY_BELOW)) {
      return 0L;
    }
    long share = amount * settings.resolveLong(BenefitKeys.POINTS_RATE) / PERCENT;
    return Math.min(share, settings.resolveLong(BenefitKeys.POINTS_MAX));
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

  private static final long PERCENT = 100L;

  static String reviewKey(UUID orderId, long productId) {
    return "review:" + orderId + ":" + productId;
  }

  static String ootdKey(UUID postId) {
    return "ootd:" + postId;
  }
}
