package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.settlement.api.SettlementDtos.BatchView;
import com.kovil.settlement.api.SettlementDtos.WeeklyStatement;
import com.kovil.settlement.internal.WeeklyStatementRepository.LedgerSum;
import com.kovil.settlement.internal.WeeklyStatementService.Created;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class WeeklyStatementServiceTest {

  private static final LocalDate MON = LocalDate.of(2026, 12, 7);
  private static final LocalDate NEXT_MON = LocalDate.of(2026, 12, 14);
  private static final Actor FINANCE = new Actor(9L, Set.of(Role.ADMIN));
  private static final UUID BATCH = UUID.fromString("0190a000-0000-7000-8000-00000000000b");

  /** Ledger fixture for one week: one 10,000 KRW order paid, released, partly refunded. */
  private static final List<LedgerSum> FIXTURE =
      List.of(
          new LedgerSum("payment_confirmed", "pg_clearing", 10_000),
          new LedgerSum("payment_confirmed", "buyer_receivable", -10_000),
          new LedgerSum("payment_confirmed", "platform_fee_revenue", 0),
          new LedgerSum("order_confirmed", "buyer_receivable", 10_000),
          new LedgerSum("order_confirmed", "seller_payable:7", -9_000),
          new LedgerSum("order_confirmed", "platform_fee_revenue", -1_000),
          new LedgerSum("refund_issued", "pg_clearing", -3_000),
          new LedgerSum("refund_issued", "platform_fee_revenue", -200),
          new LedgerSum("refund_issued", "seller_payable:7", -100),
          new LedgerSum("payout_requested", "payout_clearing", -4_000),
          new LedgerSum("payout_reversed", "payout_clearing", 1_000));

  private final WeeklyStatementRepository repository = mock(WeeklyStatementRepository.class);
  private final PayoutBatchService payouts = mock(PayoutBatchService.class);
  private final Clock clock =
      Clock.fixed(Instant.parse("2026-12-14T21:00:00Z"), WeeklyStatementService.KST);
  private WeeklyStatementService service;

  @BeforeEach
  void setUp() {
    service = new WeeklyStatementService(repository, payouts, clock);
  }

  @Test
  void totalsComeFromLedgerFixture() {
    WeeklyStatement s = WeeklyStatementService.summarize(MON, NEXT_MON, FIXTURE, 0);

    assertThat(s.paymentKrw()).isEqualTo(10_000);
    assertThat(s.refundKrw()).isEqualTo(3_000);
    assertThat(s.commissionKrw()).isEqualTo(1_200);
    assertThat(s.sellerPayableKrw()).isEqualTo(9_100);
    assertThat(s.payoutKrw()).isEqualTo(3_000);
    assertThat(s.netPayableKrw()).isEqualTo(6_100);
  }

  @Test
  void statementFollowsPaymentMinusCommissionsPlusCoverage() {
    List<LedgerSum> sums =
        List.of(
            new LedgerSum("payment_confirmed", "pg_clearing", 10_000),
            new LedgerSum("payment_confirmed", "platform_fee_revenue", 500),
            new LedgerSum("order_confirmed", "platform_fee_revenue", -1_200));

    WeeklyStatement s = WeeklyStatementService.summarize(MON, NEXT_MON, sums, 300);

    assertThat(s.commissionKrw()).isEqualTo(1_200);
    assertThat(s.salesCommissionKrw()).isEqualTo(900);
    assertThat(s.paymentCommissionKrw()).isEqualTo(300);
    assertThat(s.couponPointKrw()).isEqualTo(500);
    assertThat(s.statementKrw()).isEqualTo(10_000 - 900 - 300 + 500);
    assertThat(s.persisted()).isFalse();
  }

  @Test
  void emptyWeekIsAllZero() {
    WeeklyStatement s = WeeklyStatementService.summarize(MON, NEXT_MON, List.of(), 0);

    assertThat(s.paymentKrw()).isZero();
    assertThat(s.statementKrw()).isZero();
    assertThat(s.netPayableKrw()).isZero();
    assertThat(s.weekEnd()).isEqualTo(NEXT_MON);
  }

  @Test
  void weekOfUsesMondayToMondayInSeoul() {
    when(repository.sumsPostedBetween(any(), any())).thenReturn(FIXTURE);

    WeeklyStatement s = service.weekOf(LocalDate.of(2026, 12, 10));

    assertThat(s.weekStart()).isEqualTo(MON);
    assertThat(s.weekEnd()).isEqualTo(NEXT_MON);
    verify(repository)
        .sumsPostedBetween(
            Instant.parse("2026-12-06T15:00:00Z"), Instant.parse("2026-12-13T15:00:00Z"));
  }

  @Test
  void weekOfReturnsTheSavedStatementWhenThereIsOne() {
    WeeklyStatement saved = summarize(MON, true);
    when(repository.find(MON)).thenReturn(Optional.of(saved));

    assertThat(service.weekOf(LocalDate.of(2026, 12, 10))).isEqualTo(saved);
    verify(repository, never()).sumsPostedBetween(any(), any());
  }

  @Test
  void createWritesOnceAndReportsTheWrite() {
    when(repository.sumsPostedBetween(any(), any())).thenReturn(FIXTURE);
    when(repository.insert(any(), eq(9L), any())).thenReturn(true);

    Created created = service.create(FINANCE, MON);

    assertThat(created.created()).isTrue();
    assertThat(created.statement().persisted()).isFalse();
    verify(repository).insert(any(), eq(9L), eq(clock.instant()));
  }

  @Test
  void createOfASavedWeekReturnsTheStoredRow() {
    WeeklyStatement stored = summarize(MON, true);
    when(repository.insert(any(), any(), any())).thenReturn(false);
    when(repository.find(MON)).thenReturn(Optional.of(stored));

    Created created = service.create(null, MON);

    assertThat(created.created()).isFalse();
    assertThat(created.statement()).isEqualTo(stored);
  }

  @Test
  void payoutIsLinkedToTheSavedWeek() {
    when(repository.find(MON)).thenReturn(Optional.of(summarize(MON, true)));
    when(payouts.propose(FINANCE)).thenReturn(new BatchView(BATCH, 3));

    BatchView batch = service.proposePayout(FINANCE, MON);

    assertThat(batch.proposed()).isEqualTo(3);
    verify(repository).linkPayoutBatch(MON, BATCH);
  }

  @Test
  void payoutForAnUnsavedWeekIsNotFound() {
    when(repository.find(MON)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.proposePayout(FINANCE, MON))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.NOT_FOUND));
    verify(payouts, never()).propose(any());
  }

  @Test
  void secondPayoutForTheSameWeekIsRefused() {
    WeeklyStatement linked =
        new WeeklyStatement(MON, NEXT_MON, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, BATCH, true);
    when(repository.find(MON)).thenReturn(Optional.of(linked));

    assertThatThrownBy(() -> service.proposePayout(FINANCE, MON))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.CONFLICT));
    verify(payouts, never()).propose(any());
    verify(repository, never()).linkPayoutBatch(any(), any());
  }

  @Test
  void scheduledJobSavesTheWeekThatJustEnded() {
    WeeklyStatementService statements = mock(WeeklyStatementService.class);
    // Monday 2026-12-14 06:00 KST is the Sunday 21:00 UTC before it.
    Clock monday = Clock.fixed(Instant.parse("2026-12-13T21:00:00Z"), WeeklyStatementService.KST);

    new WeeklyStatementJob(statements, monday).runWeekly();

    verify(statements).create(null, MON);
  }

  private static WeeklyStatement summarize(LocalDate start, boolean persisted) {
    WeeklyStatement s = WeeklyStatementService.summarize(start, start.plusWeeks(1), FIXTURE, 0);
    return new WeeklyStatement(
        s.weekStart(),
        s.weekEnd(),
        s.paymentKrw(),
        s.refundKrw(),
        s.commissionKrw(),
        s.salesCommissionKrw(),
        s.paymentCommissionKrw(),
        s.couponPointKrw(),
        s.statementKrw(),
        s.sellerPayableKrw(),
        s.payoutKrw(),
        s.netPayableKrw(),
        null,
        persisted);
  }
}
