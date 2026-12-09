package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.LedgerAccounts.PAYOUT_CLEARING;
import static com.kovil.settlement.internal.LedgerAccounts.PG_CLEARING;
import static com.kovil.settlement.internal.LedgerAccounts.PLATFORM_FEE_REVENUE;

import com.kovil.settlement.api.SettlementDtos.SellerWeekLine;
import com.kovil.settlement.api.SettlementDtos.WeeklyStatement;
import com.kovil.settlement.internal.WeeklyStatementRepository.LedgerSum;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Weekly settlement statement, Monday to Monday in Asia/Seoul. Totals are summed from the ledger;
 * nothing is written. shortcut: the payment-time coupon and point coverage is not split out yet, so
 * the discount remainder posted to fee revenue at payment is left out of commission.
 */
@Service
public class WeeklyStatementService {

  static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private static final String PAYMENT_CONFIRMED = "payment_confirmed";
  private static final String REFUND_ISSUED = "refund_issued";
  private static final Set<String> RELEASE_EVENTS =
      Set.of("order_confirmed", REFUND_ISSUED, "refund_reversal");
  private static final Set<String> PAYOUT_EVENTS = Set.of("payout_requested", "payout_reversed");

  private final WeeklyStatementRepository repository;

  WeeklyStatementService(WeeklyStatementRepository repository) {
    this.repository = repository;
  }

  /** The Monday-to-Monday week that contains {@code anyDay} (Asia/Seoul). */
  public WeeklyStatement weekOf(LocalDate anyDay) {
    LocalDate start = anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    LocalDate end = start.plusWeeks(1);
    List<LedgerSum> sums =
        repository.sumsPostedBetween(
            start.atStartOfDay(KST).toInstant(), end.atStartOfDay(KST).toInstant());
    return summarize(start, end, sums);
  }

  /** Per-seller lines for the Monday-to-Monday week that contains {@code anyDay}. */
  public List<SellerWeekLine> sellerWeek(LocalDate anyDay) {
    LocalDate start = anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    LocalDate end = start.plusWeeks(1);
    return repository.sellerLinesBetween(
        start.atStartOfDay(KST).toInstant(), end.atStartOfDay(KST).toInstant());
  }

  /** Pure aggregation of ledger sums, split out so it is testable against a fixture. */
  static WeeklyStatement summarize(LocalDate weekStart, LocalDate weekEnd, List<LedgerSum> sums) {
    long payment = netDebit(sums, PG_CLEARING, Set.of(PAYMENT_CONFIRMED));
    long refund = -netDebit(sums, PG_CLEARING, Set.of(REFUND_ISSUED));
    long commission = -netDebit(sums, PLATFORM_FEE_REVENUE, RELEASE_EVENTS);
    long payable = -netPayable(sums);
    long payout = -netDebit(sums, PAYOUT_CLEARING, PAYOUT_EVENTS);
    return new WeeklyStatement(
        weekStart, weekEnd, payment, refund, commission, payable, payout, payable - payout);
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
