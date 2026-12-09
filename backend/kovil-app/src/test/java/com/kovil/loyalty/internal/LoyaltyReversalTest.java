package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderEvents;
import com.kovil.settlement.api.SettlementInbound;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** ADR-MRP-1 points rules: pro-rata clawback, restore of spend, owed when the balance is short. */
class LoyaltyReversalTest {

  private static PointsPolicyStore policyStore() {
    PointsPolicyStore store = mock(PointsPolicyStore.class);
    when(store.current()).thenReturn(PointsPolicyTest.DEFAULTS);
    return store;
  }

  private static final long BUYER = 7L;
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-08T03:00:00Z"), ZoneOffset.UTC);

  @Test
  void shareRoundsHalfUpAndIsExact() {
    assertThat(LoyaltyReversals.share(1_000L, 60_000L, 100_000L)).isEqualTo(600L);
    assertThat(LoyaltyReversals.share(1_000L, 100_000L, 100_000L)).isEqualTo(1_000L);
    assertThat(LoyaltyReversals.share(1L, 1L, 2L)).isEqualTo(1L);
  }

  @Test
  void partialReturnClawsBackOnlyItsProRataShare() {
    UUID order = UUID.randomUUID();
    LoyaltyLedgerRepository repo = mock(LoyaltyLedgerRepository.class);
    LoyaltyLedger ledger = mock(LoyaltyLedger.class);
    LoyaltyQueryRepository queries = mock(LoyaltyQueryRepository.class);
    UUID sellerOrder = UUID.randomUUID();
    UUID refund = UUID.randomUUID();
    when(repo.orderIdOfSellerOrder(sellerOrder)).thenReturn(Optional.of(order));
    when(queries.orderFact(order))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.OrderFact(BUYER, 100_000L)));
    when(repo.journalPoints(BUYER, LoyaltyLedger.EARN_PURCHASE, "order:" + order))
        .thenReturn(1_000L);
    when(repo.journalPoints(BUYER, LoyaltyLedger.SPEND_CHECKOUT, "order:" + order)).thenReturn(0L);
    when(repo.journalPointsWithPrefix(anyLong(), anyString(), anyString())).thenReturn(0L);

    new LoyaltyReversals(ledger, repo, queries)
        .onSellerOrderRefunded(
            new SettlementInbound.SellerOrderRefunded(refund, sellerOrder, 60_000L));

    verify(ledger).reverseEarned(BUYER, "order:" + order + ":return:" + refund, 600L);
    verify(ledger, never()).restoreSpent(anyLong(), anyString(), anyLong());
  }

  @Test
  void cancelAfterPartialReturnDoesNotClawBackTwice() {
    UUID order = UUID.randomUUID();
    LoyaltyLedgerRepository repo = mock(LoyaltyLedgerRepository.class);
    LoyaltyLedger ledger = mock(LoyaltyLedger.class);
    LoyaltyQueryRepository queries = mock(LoyaltyQueryRepository.class);
    when(queries.orderFact(order))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.OrderFact(BUYER, 100_000L)));
    when(repo.journalPoints(BUYER, LoyaltyLedger.EARN_PURCHASE, "order:" + order))
        .thenReturn(1_000L);
    when(repo.journalPoints(BUYER, LoyaltyLedger.SPEND_CHECKOUT, "order:" + order))
        .thenReturn(500L);
    when(repo.journalPointsWithPrefix(BUYER, LoyaltyLedger.REVERSE_EARN, "order:" + order + ":"))
        .thenReturn(600L);
    when(repo.journalPointsWithPrefix(BUYER, LoyaltyLedger.RESTORE_SPEND, "order:" + order + ":"))
        .thenReturn(300L);

    new LoyaltyReversals(ledger, repo, queries)
        .onOrderCancelled(new OrderEvents.OrderCancelled(order, BUYER, "BUYER_CANCEL"));

    verify(ledger).reverseEarned(BUYER, "order:" + order + ":cancel", 400L);
    verify(ledger).restoreSpent(BUYER, "order:" + order + ":cancel", 200L);
  }

  @Test
  void clawbackBeyondBalanceIsRecordedAsOwedAndKeepsCashRefundOut() {
    LoyaltyLedgerRepository repo = mock(LoyaltyLedgerRepository.class);
    UUID lot = UUID.randomUUID();
    when(repo.insertJournal(any(), eq(BUYER), anyString(), anyString(), anyLong()))
        .thenReturn(true);
    when(repo.lockOpenLots(eq(BUYER), any()))
        .thenReturn(List.of(new LoyaltyLedgerRepository.Lot(lot, BUYER, 100L)));

    new LoyaltyLedger(repo, CLOCK, policyStore()).reverseEarned(BUYER, "k", 250L);

    verify(repo).addDebit(BUYER, 100L);
    verify(repo).addOwed(BUYER, 150L);
  }

  @Test
  void restoringSpendRepaysOwedBeforeCreatingSpendableLot() {
    LoyaltyLedgerRepository repo = mock(LoyaltyLedgerRepository.class);
    when(repo.insertJournal(any(), eq(BUYER), anyString(), anyString(), anyLong()))
        .thenReturn(true);
    when(repo.lockOwed(BUYER)).thenReturn(80L);

    new LoyaltyLedger(repo, CLOCK, policyStore()).restoreSpent(BUYER, "k", 200L);

    verify(repo).addOwed(BUYER, -80L);
    verify(repo).addCredit(BUYER, 120L);
  }

  @Test
  void priceProtectionCreditIsEarnedAndTakenBackByClaimKey() {
    LoyaltyLedgerRepository repo = mock(LoyaltyLedgerRepository.class);
    LoyaltyLedger ledger = mock(LoyaltyLedger.class);
    UUID claim = UUID.randomUUID();
    LoyaltyReversals reversals =
        new LoyaltyReversals(ledger, repo, mock(LoyaltyQueryRepository.class));

    reversals.onPriceProtectionClaimed(
        new com.kovil.priceprotect.api.PriceProtectionEvents.Claimed(claim, BUYER, 3_000L));
    reversals.onPriceProtectionReversed(
        new com.kovil.priceprotect.api.PriceProtectionEvents.Reversed(claim, BUYER, 3_000L));

    verify(ledger).earn(BUYER, LoyaltyLedger.EARN_PRICE_PROTECTION, "pp:" + claim, 3_000L);
    verify(ledger).reverseEarned(BUYER, "pp:" + claim, 3_000L);
  }
}
