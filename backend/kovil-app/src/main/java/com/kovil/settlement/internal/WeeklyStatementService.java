package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.LedgerAccounts.PAYOUT_CLEARING;
import static com.kovil.settlement.internal.LedgerAccounts.PG_CLEARING;
import static com.kovil.settlement.internal.LedgerAccounts.PLATFORM_FEE_REVENUE;

import com.kovil.settlement.api.SettlementDtos.BatchView;
import com.kovil.settlement.api.SettlementDtos.WeeklyStatement;
import com.kovil.settlement.internal.WeeklyStatementRepository.LedgerSum;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Weekly settlement statement, Monday to Monday in Asia/Seoul. Totals are summed from the ledger.
 * The live figure is computed on read; create() saves it once per week and the payout batch is
 * linked to the saved row. The coupon and point coverage is the discount remainder booked to fee
 * revenue at payment. shortcut: the PG pass-through share of the release fee comes from the seller
 * lines released in the week, so a later partial refund does not move it between the two
 * commissions.
 */
@Service
public class WeeklyStatementService {

  static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private static final String PAYMENT_CONFIRMED = "payment_confirmed";
  private static final String REFUND_ISSUED = "refund_issued";
  private static final Set<String> RELEASE_EVENTS =
      Set.of("order_confirmed", REFUND_ISSUED, "refund_reversal");
  private static final Set<String> PAYOUT_EVENTS = Set.of("payout_requested", "payout_reversed");

  /** The persisted result of create(): the statement and whether this call wrote it. */
  public record Created(WeeklyStatement statement, boolean created) {}

  private final WeeklyStatementRepository repository;
  private final PayoutBatchService payouts;
  private final Clock clock;

  WeeklyStatementService(
      WeeklyStatementRepository repository, PayoutBatchService payouts, Clock clock) {
    this.repository = repository;
    this.payouts = payouts;
    this.clock = clock;
  }

  /**
   * The saved statement for the Monday-to-Monday week that contains {@code anyDay}, else the live
   * one.
   */
  public WeeklyStatement weekOf(LocalDate anyDay) {
    LocalDate start = mondayOf(anyDay);
    return repository.find(start).orElseGet(() -> live(start));
  }

  /** Saves the week's statement once. A week already saved is returned as it is. */
  @Transactional
  public Created create(Actor actor, LocalDate anyDay) {
    LocalDate start = mondayOf(anyDay);
    Long createdBy = actor == null ? null : actor.userId();
    WeeklyStatement saved = asSaved(live(start));
    if (repository.insert(saved, createdBy, clock.instant())) {
      return new Created(saved, true);
    }
    return new Created(repository.find(start).orElseThrow(), false);
  }

  /** Proposes the payout batch for the week's sellers and links it to the saved statement. */
  @Transactional
  public BatchView proposePayout(Actor actor, LocalDate weekStart) {
    WeeklyStatement saved =
        repository
            .find(weekStart)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.NOT_FOUND,
                        "Weekly statement is not saved for this week"));
    if (saved.payoutBatchId() != null) {
      throw new ApiException(
          HttpStatus.CONFLICT, "STATEMENT_PAYOUT_LINKED", "This week already has a payout batch");
    }
    BatchView batch = payouts.propose(actor);
    repository.linkPayoutBatch(weekStart, batch.batchId());
    return batch;
  }

  private WeeklyStatement live(LocalDate start) {
    LocalDate end = start.plusWeeks(1);
    Instant from = start.atStartOfDay(KST).toInstant();
    Instant to = end.atStartOfDay(KST).toInstant();
    List<LedgerSum> sums = repository.sumsPostedBetween(from, to);
    return summarize(start, end, sums, repository.pgFeeReleasedBetween(from, to));
  }

  private static WeeklyStatement asSaved(WeeklyStatement live) {
    return new WeeklyStatement(
        live.weekStart(),
        live.weekEnd(),
        live.paymentKrw(),
        live.refundKrw(),
        live.commissionKrw(),
        live.salesCommissionKrw(),
        live.paymentCommissionKrw(),
        live.couponPointKrw(),
        live.statementKrw(),
        live.sellerPayableKrw(),
        live.payoutKrw(),
        live.netPayableKrw(),
        null,
        false);
  }

  private static LocalDate mondayOf(LocalDate anyDay) {
    return anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
  }

  /** Pure aggregation of ledger sums, split out so it is testable against a fixture. */
  static WeeklyStatement summarize(
      LocalDate weekStart, LocalDate weekEnd, List<LedgerSum> sums, long paymentCommission) {
    long payment = netDebit(sums, PG_CLEARING, Set.of(PAYMENT_CONFIRMED));
    long refund = -netDebit(sums, PG_CLEARING, Set.of(REFUND_ISSUED));
    long commission = -netDebit(sums, PLATFORM_FEE_REVENUE, RELEASE_EVENTS);
    long salesCommission = commission - paymentCommission;
    long coupon = netDebit(sums, PLATFORM_FEE_REVENUE, Set.of(PAYMENT_CONFIRMED));
    long statement = payment - salesCommission - paymentCommission + coupon;
    long payable = -netPayable(sums);
    long payout = -netDebit(sums, PAYOUT_CLEARING, PAYOUT_EVENTS);
    return new WeeklyStatement(
        weekStart,
        weekEnd,
        payment,
        refund,
        commission,
        salesCommission,
        paymentCommission,
        coupon,
        statement,
        payable,
        payout,
        payable - payout,
        null,
        false);
  }

  private static long netDebit(List<LedgerSum> sums, String account, Set<String> events) {
    return sums.stream()
        .filter(s -> s.account().equals(account) && events.contains(s.eventType()))
        .mapToLong(LedgerSum::amountKrw)
        .sum();
  }

  private static long netPayable(List<LedgerSum> sums) {
    return sums.stream()
        .filter(
            s ->
                s.account().startsWith(LedgerAccounts.SELLER_PAYABLE_PREFIX)
                    && RELEASE_EVENTS.contains(s.eventType()))
        .mapToLong(LedgerSum::amountKrw)
        .sum();
  }
}
