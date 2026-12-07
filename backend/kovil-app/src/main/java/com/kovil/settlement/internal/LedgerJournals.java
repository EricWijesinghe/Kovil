package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.LedgerAccounts.BUYER_RECEIVABLE;
import static com.kovil.settlement.internal.LedgerAccounts.MARKETING_EXPENSE;
import static com.kovil.settlement.internal.LedgerAccounts.PAYOUT_CLEARING;
import static com.kovil.settlement.internal.LedgerAccounts.PG_CLEARING;
import static com.kovil.settlement.internal.LedgerAccounts.PLATFORM_FEE_REVENUE;
import static com.kovil.settlement.internal.LedgerAccounts.POINTS_LIABILITY;
import static com.kovil.settlement.internal.LedgerAccounts.sellerPayable;

import java.util.List;

/**
 * Pure journal builders. Every list sums to zero; LedgerJournalsPropertyTest checks this over
 * random inputs. The shipping and discount remainder of a payment is booked as platform revenue
 * (shortcut: no carrier cost or coupon accounts until P5).
 */
final class LedgerJournals {

  private LedgerJournals() {}

  static List<JournalLine> paymentConfirmed(long amountKrw, long grossSumKrw) {
    return List.of(
        new JournalLine(PG_CLEARING, amountKrw),
        new JournalLine(BUYER_RECEIVABLE, -grossSumKrw),
        new JournalLine(PLATFORM_FEE_REVENUE, grossSumKrw - amountKrw));
  }

  /** 구매확정 or D+N: buyer obligation moves to the seller payable and the platform fee. */
  static List<JournalLine> orderReleased(
      long sellerId, long grossKrw, long payableKrw, long feeKrw) {
    return List.of(
        new JournalLine(BUYER_RECEIVABLE, grossKrw),
        new JournalLine(sellerPayable(sellerId), -payableKrw),
        new JournalLine(PLATFORM_FEE_REVENUE, -feeKrw));
  }

  /** Cash back to the buyer. Pairs with {@link #releaseReversed} when the order was released. */
  static List<JournalLine> refundIssued(long grossKrw) {
    return List.of(
        new JournalLine(BUYER_RECEIVABLE, grossKrw), new JournalLine(PG_CLEARING, -grossKrw));
  }

  /** Claws back the seller share of a refund of grossKrw; payable and fee portions sum to it. */
  static List<JournalLine> releaseReversed(
      long sellerId, long grossKrw, long payableKrw, long feeKrw) {
    return List.of(
        new JournalLine(sellerPayable(sellerId), payableKrw),
        new JournalLine(PLATFORM_FEE_REVENUE, feeKrw),
        new JournalLine(BUYER_RECEIVABLE, -grossKrw));
  }

  /** Holds funds for a proposed payout. */
  static List<JournalLine> payoutRequested(long sellerId, long amountKrw) {
    return List.of(
        new JournalLine(sellerPayable(sellerId), amountKrw),
        new JournalLine(PAYOUT_CLEARING, -amountKrw));
  }

  static List<JournalLine> payoutReversed(long sellerId, long amountKrw) {
    return List.of(
        new JournalLine(PAYOUT_CLEARING, amountKrw),
        new JournalLine(sellerPayable(sellerId), -amountKrw));
  }

  /** Price-protection credit paid in points: expense recognized, points owed to the buyer. */
  static List<JournalLine> marketingExpense(long amountKrw) {
    return List.of(
        new JournalLine(MARKETING_EXPENSE, amountKrw),
        new JournalLine(POINTS_LIABILITY, -amountKrw));
  }

  static List<JournalLine> marketingExpenseReversed(long amountKrw) {
    return List.of(
        new JournalLine(MARKETING_EXPENSE, -amountKrw),
        new JournalLine(POINTS_LIABILITY, amountKrw));
  }
}
