package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.settlement.api.SettlementDtos.WeeklySellers;
import com.kovil.settlement.internal.WeeklyStatementRepository.LedgerSum;
import com.kovil.settlement.internal.WeeklyStatementRepository.SellerLines;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WeeklySellersTest {

  private static final LocalDate WEEK = LocalDate.parse("2026-12-07");

  @Test
  void payableIsNegatedCreditPerSeller() {
    List<LedgerSum> postings =
        List.of(
            new LedgerSum("order_confirmed", "seller_payable:20", -1_000L),
            new LedgerSum("refund_issued", "seller_payable:20", 300L),
            new LedgerSum("order_confirmed", "seller_payable:21", -500L));

    assertThat(WeeklyStatementService.payableBySeller(postings))
        .containsEntry(20L, 700L)
        .containsEntry(21L, 500L);
  }

  @Test
  void mergeKeepsLineAndPayableSellersAndCountsPayees() {
    List<SellerLines> lines = List.of(new SellerLines(20L, 2, 50_000L, 2_000L, 1_000L));
    Map<Long, Long> payable = Map.of(20L, 47_000L, 21L, 0L, 22L, 9_000L);

    WeeklySellers result = WeeklyStatementService.merge(WEEK, lines, payable);

    assertThat(result.sellerCount()).isEqualTo(2);
    assertThat(result.sellers()).hasSize(3);
    assertThat(result.sellers().get(0).sellerId()).isEqualTo(20L);
    assertThat(result.sellers().get(0).lineCount()).isEqualTo(2);
    assertThat(result.sellers().get(0).payableKrw()).isEqualTo(47_000L);
    assertThat(result.sellers().get(1).sellerId()).isEqualTo(21L);
    assertThat(result.sellers().get(1).lineCount()).isZero();
  }

  @Test
  void payablesSumToStatementPayableAcrossSellers() {
    Map<Long, Long> payable = Map.of(20L, 47_000L, 22L, 9_000L);

    long total =
        WeeklyStatementService.merge(WEEK, List.of(), payable).sellers().stream()
            .mapToLong(r -> r.payableKrw())
            .sum();

    assertThat(total).isEqualTo(56_000L);
  }
}
