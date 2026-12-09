package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.PayoutView;
import com.kovil.settlement.api.SettlementDtos.SellerWeeklyStatement;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Weekly seller statements (A-19). A week runs Monday to Monday in Asia/Seoul and counts lines
 * released (purchase confirmed) in it. Paying a statement proposes a payout of its payable amount.
 */
@Service
public class SellerStatementService {

  static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private final SellerStatementRepository repository;
  private final PayoutService payouts;

  SellerStatementService(SellerStatementRepository repository, PayoutService payouts) {
    this.repository = repository;
    this.payouts = payouts;
  }

  /**
   * Writes the statements of the Monday-to-Monday week that contains {@code anyDay}. Idempotent.
   */
  @Transactional
  public List<SellerWeeklyStatement> issue(LocalDate anyDay) {
    LocalDate start = weekStart(anyDay);
    LocalDate end = start.plusWeeks(1);
    repository.insertWeek(
        start, end, start.atStartOfDay(KST).toInstant(), end.atStartOfDay(KST).toInstant());
    return repository.statementsOfWeek(start);
  }

  @Transactional(readOnly = true)
  public List<SellerWeeklyStatement> statements(LocalDate anyDay) {
    return repository.statementsOfWeek(weekStart(anyDay));
  }

  /** Proposes the payout of a statement once. The payout goes through the normal approval flow. */
  @Transactional
  public SellerWeeklyStatement requestPayout(Actor actor, UUID statementId) {
    SellerWeeklyStatement statement =
        repository
            .lock(statementId)
            .orElseThrow(() -> ProblemException.notFound("statement not found"));
    if (statement.payoutId() != null) {
      throw ProblemException.conflict("statement.paid", "a payout is already requested");
    }
    if (statement.payableKrw() <= 0) {
      throw ProblemException.conflict("statement.nothing_due", "statement has nothing payable");
    }
    PayoutView payout = payouts.propose(actor, statement.sellerId(), statement.payableKrw());
    repository.linkPayout(statementId, payout.id());
    return new SellerWeeklyStatement(
        statement.id(),
        statement.sellerId(),
        statement.weekStart(),
        statement.weekEnd(),
        statement.paymentKrw(),
        statement.salesCommissionKrw(),
        statement.paymentCommissionKrw(),
        statement.couponPointKrw(),
        statement.payableKrw(),
        payout.id());
  }

  static LocalDate weekStart(LocalDate anyDay) {
    return anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
  }
}
