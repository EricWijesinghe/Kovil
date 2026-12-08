package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.settlement.api.SettlementDtos.WeeklyStatement;
import com.kovil.settlement.internal.WeeklyStatementRepository.LedgerSum;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class WeeklyStatementServiceTest {

  private static final LocalDate MON = LocalDate.of(2026, 12, 7);
  private static final LocalDate NEXT_MON = LocalDate.of(2026, 12, 14);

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

  @Test
  void totalsComeFromLedgerFixture() {
    WeeklyStatement s = WeeklyStatementService.summarize(MON, NEXT_MON, FIXTURE);

    assertThat(s.paymentKrw()).isEqualTo(10_000);
    assertThat(s.refundKrw()).isEqualTo(3_000);
    assertThat(s.commissionKrw()).isEqualTo(1_200);
    assertThat(s.sellerPayableKrw()).isEqualTo(9_100);
    assertThat(s.payoutKrw()).isEqualTo(3_000);
    assertThat(s.netPayableKrw()).isEqualTo(6_100);
  }

  @Test
  void emptyWeekIsAllZero() {
    WeeklyStatement s = WeeklyStatementService.summarize(MON, NEXT_MON, List.of());

    assertThat(s.paymentKrw()).isZero();
    assertThat(s.netPayableKrw()).isZero();
    assertThat(s.weekEnd()).isEqualTo(NEXT_MON);
  }

  @Test
  void weekOfUsesMondayToMondayInSeoul() {
    WeeklyStatementRepository repository = mock(WeeklyStatementRepository.class);
    when(repository.sumsPostedBetween(any(), any())).thenReturn(FIXTURE);
    WeeklyStatementService service = new WeeklyStatementService(repository);

    WeeklyStatement s = service.weekOf(LocalDate.of(2026, 12, 10));

    assertThat(s.weekStart()).isEqualTo(MON);
    assertThat(s.weekEnd()).isEqualTo(NEXT_MON);
    verify(repository)
        .sumsPostedBetween(
            Instant.parse("2026-12-06T15:00:00Z"), Instant.parse("2026-12-13T15:00:00Z"));
  }
}
