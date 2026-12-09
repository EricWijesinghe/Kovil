package com.kovil.loyalty.internal;

import com.kovil.loyalty.api.AdminPointsDtos.ManualPointsRequest;
import com.kovil.loyalty.api.AdminPointsDtos.MemberPoints;
import com.kovil.loyalty.api.AdminPointsDtos.PointPolicyRequest;
import com.kovil.loyalty.api.AdminPointsDtos.PointPolicyView;
import com.kovil.loyalty.api.AdminPointsDtos.PointsTotals;
import com.kovil.loyalty.internal.PointsAdminRepository.Account;
import com.kovil.loyalty.internal.PointsAdminRepository.KindTotal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff points screens: policy, monthly totals, member history, manual grant and reclaim. */
@Service
public class PointsAdminService {

  static final int MEMBER_HISTORY_LIMIT = 100;

  private final PointsAdminRepository repo;
  private final LoyaltyLedgerRepository ledgerRepo;
  private final LoyaltyLedger ledger;
  private final Clock clock;

  PointsAdminService(
      PointsAdminRepository repo,
      LoyaltyLedgerRepository ledgerRepo,
      LoyaltyLedger ledger,
      Clock clock) {
    this.repo = repo;
    this.ledgerRepo = ledgerRepo;
    this.ledger = ledger;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public PointPolicyView policy() {
    return view(ledgerRepo.policy());
  }

  @Transactional
  public PointPolicyView changePolicy(long actorId, PointPolicyRequest request) {
    PointPolicy next =
        new PointPolicy(
            request.reviewTextPoints(),
            request.reviewPhotoPoints(),
            request.ootdPoints(),
            request.commentPoints(),
            request.commentDailyMax(),
            request.validityMonths());
    repo.updatePolicy(next, actorId);
    return view(next);
  }

  @Transactional(readOnly = true)
  public PointsTotals totals() {
    Instant now = clock.instant();
    return totals(
        YearMonth.from(now.atZone(LoyaltyPolicy.CHECKIN_ZONE)), repo.totalsSince(monthStart(now)));
  }

  @Transactional(readOnly = true)
  public MemberPoints member(long userId) {
    requireMember(userId);
    return memberView(userId);
  }

  /** A replayed request id posts nothing and returns the current balance. */
  @Transactional
  public MemberPoints grant(long actorId, long userId, ManualPointsRequest request) {
    return manual(actorId, userId, request, "GRANT");
  }

  @Transactional
  public MemberPoints reclaim(long actorId, long userId, ManualPointsRequest request) {
    return manual(actorId, userId, request, "RECLAIM");
  }

  private MemberPoints manual(
      long actorId, long userId, ManualPointsRequest request, String action) {
    requireMember(userId);
    String reason = request.reason().strip();
    if (!repo.insertAction(
        request.requestId(), userId, action, request.points(), reason, actorId)) {
      return memberView(userId);
    }
    String key = "admin:" + request.requestId();
    if ("GRANT".equals(action)) {
      ledger.earn(userId, LoyaltyLedger.EARN_ADMIN, key, request.points());
    } else {
      ledger.reverseEarned(userId, key, request.points());
    }
    return memberView(userId);
  }

  private MemberPoints memberView(long userId) {
    Account account = repo.account(userId);
    return new MemberPoints(
        userId, account.balance(), account.owed(), repo.entries(userId, MEMBER_HISTORY_LIMIT));
  }

  private void requireMember(long userId) {
    if (!repo.userExists(userId)) {
      throw LoyaltyErrors.memberNotFound();
    }
  }

  /** Start of the KST calendar month containing {@code now}. */
  static Instant monthStart(Instant now) {
    return now.atZone(LoyaltyPolicy.CHECKIN_ZONE)
        .toLocalDate()
        .withDayOfMonth(1)
        .atStartOfDay(LoyaltyPolicy.CHECKIN_ZONE)
        .toInstant();
  }

  /**
   * Issued = every earn kind; used = checkout spend; expired or reclaimed = expiry and clawbacks.
   */
  static PointsTotals totals(YearMonth month, List<KindTotal> booked) {
    long issued = 0L;
    long used = 0L;
    long gone = 0L;
    for (KindTotal row : booked) {
      switch (row.kind()) {
        case LoyaltyLedger.SPEND_CHECKOUT -> used += row.points();
        case LoyaltyLedger.EXPIRE, LoyaltyLedger.REVERSE_EARN -> gone += row.points();
        default -> {
          if (row.kind().startsWith("EARN_")) {
            issued += row.points();
          }
        }
      }
    }
    return new PointsTotals(month.toString(), issued, used, gone);
  }

  static PointPolicyView view(PointPolicy p) {
    return new PointPolicyView(
        p.reviewTextPoints(),
        p.reviewPhotoPoints(),
        p.ootdPoints(),
        p.commentPoints(),
        p.commentDailyMax(),
        p.validityMonths());
  }
}
