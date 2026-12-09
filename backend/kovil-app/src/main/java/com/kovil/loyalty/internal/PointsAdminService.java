package com.kovil.loyalty.internal;

import com.kovil.loyalty.api.LoyaltyAdminDtos.Adjustment;
import com.kovil.loyalty.api.LoyaltyAdminDtos.MemberPoints;
import com.kovil.loyalty.api.LoyaltyAdminDtos.PolicyView;
import com.kovil.loyalty.api.LoyaltyAdminDtos.Totals;
import com.kovil.shared.id.Ids;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff points operations: policy, totals, member history, manual grant and reclaim. */
@Service
public class PointsAdminService {

  private final PointsPolicyStore policy;
  private final PointsAdminRepository admin;
  private final LoyaltyLedger ledger;
  private final LoyaltyQueryRepository queries;
  private final Clock clock;

  PointsAdminService(
      PointsPolicyStore policy,
      PointsAdminRepository admin,
      LoyaltyLedger ledger,
      LoyaltyQueryRepository queries,
      Clock clock) {
    this.clock = clock;
    this.policy = policy;
    this.admin = admin;
    this.ledger = ledger;
    this.queries = queries;
  }

  @Transactional(readOnly = true)
  public PolicyView policy() {
    return toView(policy.current());
  }

  /** Validation happens in the PointsPolicy record; a bad value throws before any write. */
  @Transactional
  public PolicyView updatePolicy(PolicyView next, long actorId) {
    PointsPolicy checked =
        new PointsPolicy(
            next.minUsePoints(),
            next.reviewTextPoints(),
            next.reviewPhotoPoints(),
            next.reviewMinChars(),
            next.ootdPoints(),
            next.commentPoints(),
            next.commentDailyMax(),
            next.reclaimWindowDays(),
            next.expiryMonths());
    policy.update(checked, actorId);
    return toView(checked);
  }

  @Transactional(readOnly = true)
  public Totals totals() {
    return admin.totals();
  }

  @Transactional(readOnly = true)
  public MemberPoints member(UUID memberId, long userId, int limit) {
    LoyaltyQueryRepository.Account account =
        queries.account(userId).orElse(new LoyaltyQueryRepository.Account(0L, "BRONZE"));
    return new MemberPoints(
        memberId,
        account.balance(),
        account.tier(),
        queries.history(userId, limit),
        admin.adjustments(userId, limit));
  }

  /** Manual grant: a 12-month lot posted under EARN_ADMIN, logged with its reason. */
  @Transactional
  public Adjustment grant(long userId, long points, String reason, long actorId) {
    UUID id = Ids.newUuidV7();
    admin.insertAdjustment(id, userId, "GRANT", points, reason, actorId);
    ledger.earn(userId, LoyaltyLedger.EARN_ADMIN, adjustmentKey(id), points);
    return new Adjustment(id, "GRANT", points, reason, clock.instant());
  }

  /** Manual reclaim: claws back up to the balance; owed amounts are never created by staff. */
  @Transactional
  public Adjustment reclaim(long userId, long points, String reason, long actorId) {
    long balance = queries.account(userId).map(LoyaltyQueryRepository.Account::balance).orElse(0L);
    if (points > balance) {
      throw LoyaltyErrors.insufficient();
    }
    UUID id = Ids.newUuidV7();
    admin.insertAdjustment(id, userId, "RECLAIM", points, reason, actorId);
    ledger.reverseEarned(userId, adjustmentKey(id), points);
    return new Adjustment(id, "RECLAIM", points, reason, clock.instant());
  }

  static String adjustmentKey(UUID id) {
    return "admin:" + id;
  }

  private static PolicyView toView(PointsPolicy p) {
    return new PolicyView(
        p.minUsePoints(),
        p.reviewTextPoints(),
        p.reviewPhotoPoints(),
        p.reviewMinChars(),
        p.ootdPoints(),
        p.commentPoints(),
        p.commentDailyMax(),
        p.reclaimWindowDays(),
        p.expiryMonths());
  }
}
