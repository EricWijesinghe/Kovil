package com.kovil.loyalty.internal;

import com.kovil.community.api.CommunityRewards.CommentReward;
import com.kovil.loyalty.api.LoyaltyApi;
import com.kovil.loyalty.api.LoyaltyApi.PointsReversal;
import com.kovil.loyalty.api.LoyaltyDtos.BalanceView;
import com.kovil.loyalty.api.LoyaltyDtos.HistoryItem;
import com.kovil.order.api.PointsRedemptionRule;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Balance, history and the checkout spend port. Reads run after due expiry is applied. */
@Service
public class LoyaltyService implements LoyaltyApi, PointsRedemptionRule {

  private final LoyaltyLedger ledger;
  private final LoyaltyQueryRepository queries;
  private final Clock clock;
  private final LoyaltyReversals reversals;
  private final PointsPolicyStore policy;
  private final ActivityPoints activity;

  LoyaltyService(
      LoyaltyLedger ledger,
      LoyaltyQueryRepository queries,
      Clock clock,
      LoyaltyReversals reversals,
      PointsPolicyStore policy,
      ActivityPoints activity) {
    this.activity = activity;
    this.reversals = reversals;
    this.ledger = ledger;
    this.queries = queries;
    this.clock = clock;
    this.policy = policy;
  }

  @Override
  @Transactional(readOnly = true)
  public PointsReversal previewReversal(long buyerId, UUID orderId, long returnedKrw) {
    return reversals.preview(buyerId, orderId, returnedKrw);
  }

  @Override
  @Transactional
  public void spendAtCheckout(long buyerId, UUID orderId, long points, long orderTotalKrw) {
    if (points <= 0) {
      throw LoyaltyErrors.invalid("points must be positive");
    }
    requireRedeemable(points, orderTotalKrw);
    ledger.spend(buyerId, "order:" + orderId, points);
  }

  @Override
  public void requireRedeemable(long points, long orderTotalKrw) {
    long minUse = policy.current().minUsePoints();
    if (points < minUse) {
      throw LoyaltyErrors.belowMinimumUse(minUse);
    }
    long cap = LoyaltyPolicy.maxSpendFor(orderTotalKrw);
    if (points > cap) {
      throw LoyaltyErrors.capExceeded(cap);
    }
  }

  // Fully qualified: the internal PointsPolicy record shares the simple name.
  public com.kovil.loyalty.api.LoyaltyDtos.PointsPolicy policy() {
    // The admin-edited policy row (internal PointsPolicy), exposed as the buyer-facing DTO.
    var current = policy.current();
    return new com.kovil.loyalty.api.LoyaltyDtos.PointsPolicy(
        current.ootdPoints(), current.commentPoints(), current.reclaimWindowDays());
  }

  @Transactional
  public BalanceView balance(long userId) {
    ledger.expireDue(userId);
    LoyaltyQueryRepository.Account account =
        queries.account(userId).orElse(new LoyaltyQueryRepository.Account(0L, Tier.BRONZE.name()));
    Tier tier = Tier.named(account.tier());
    boolean checkedIn =
        queries.hasJournal(
            userId, LoyaltyLedger.EARN_CHECKIN, LoyaltyPolicy.checkinDateKey(clock.instant()));
    Instant now = clock.instant();
    LoyaltyQueryRepository.Expiring expiring =
        queries.expiringBetween(
            userId, now, now.plus(LoyaltyPolicy.EXPIRY_NOTICE_DAYS, ChronoUnit.DAYS));
    return new BalanceView(
        account.balance(),
        tier.name(),
        tier.earnRateBp(),
        LoyaltyPolicy.MAX_SPEND_BP,
        checkedIn,
        expiring.points(),
        expiring.firstAt());
  }

  @Transactional
  public List<HistoryItem> history(long userId, int limit) {
    ledger.expireDue(userId);
    return queries.history(userId, limit);
  }

  @Transactional
  public long earnOotd(long buyerId, UUID postId) {
    return activity.earnOotd(buyerId, postId) ? policy.current().ootdPoints() : 0L;
  }

  @Transactional
  public CommentReward earnComment(long userId, long commentId) {
    PointsPolicy p = policy.current();
    long granted = activity.earnComment(userId, commentId) ? p.commentPoints() : 0L;
    long today = activity.commentsEarnedToday(userId) * p.commentPoints();
    return new CommentReward(granted, today, p.commentDailyMax() * p.commentPoints());
  }
}
