package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.LedgerJournals.orderReleased;
import static com.kovil.settlement.internal.LedgerJournals.refundIssued;
import static com.kovil.settlement.internal.LedgerJournals.releaseReversed;

import com.kovil.settlement.internal.SettlementRepository.SettlementRow;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * One transaction per seller order. Called through the proxy so each release or reversal commits on
 * its own.
 */
@Component
class SettlementPosting {

  private final SettlementRepository repository;
  private final LedgerPoster poster;
  private final Clock clock;

  SettlementPosting(SettlementRepository repository, LedgerPoster poster, Clock clock) {
    this.repository = repository;
    this.poster = poster;
    this.clock = clock;
  }

  /** Returns false when the line is not pending (already released or reversed). */
  @Transactional
  public boolean release(UUID sellerOrderId) {
    SettlementRow row = repository.lockRow(sellerOrderId).orElse(null);
    if (row == null || !"PENDING".equals(row.status())) {
      return false;
    }
    poster.postOnce(
        "order_confirmed",
        sellerOrderId,
        orderReleased(
            row.sellerId(),
            row.remainingGrossKrw(),
            row.remainingPayableKrw(),
            row.remainingFeeKrw()));
    repository.markReleased(sellerOrderId, clock.instant());
    return true;
  }

  /**
   * Refund of amountKrw against one seller order line, keyed by refundId so a replay is a no-op.
   * The seller payable and platform fee give back their pro-rata share of the refund: the fee share
   * is cumulative-rounded (round(fee * refunded / gross)), so repeated partial refunds sum exactly
   * and never exceed the original split. A PENDING line is reduced so the later release pays the
   * remainder; a RELEASED line is clawed back now. The line is REVERSED when fully refunded.
   */
  @Transactional
  public boolean reverse(UUID refundId, UUID sellerOrderId, long amountKrw) {
    return reverse(refundId, sellerOrderId, amountKrw, 0L, 0L);
  }

  /** As above, with the coupon recovery the buyer keeps; see ADR-MRP-1 rev.1. */
  @Transactional
  public boolean reverse(
      UUID refundId, UUID sellerOrderId, long amountKrw, long recoveryKrw, long sellerRecoveryKrw) {
    SettlementRow row =
        repository
            .lockRow(sellerOrderId)
            .orElseThrow(() -> new IllegalStateException("no settlement line " + sellerOrderId));
    if ("REVERSED".equals(row.status())) {
      return false;
    }
    if (amountKrw <= 0 || amountKrw > row.remainingGrossKrw()) {
      throw new IllegalArgumentException("refund exceeds unrefunded amount for " + sellerOrderId);
    }
    if (recoveryKrw < 0
        || recoveryKrw > amountKrw
        || sellerRecoveryKrw < 0
        || sellerRecoveryKrw > recoveryKrw) {
      throw new IllegalArgumentException("coupon recovery out of range for " + sellerOrderId);
    }
    List<JournalLine> issued =
        refundIssued(row.sellerId(), amountKrw, recoveryKrw, sellerRecoveryKrw);
    if (poster.postOnce("refund_issued", refundId, issued).isEmpty()) {
      return false;
    }
    long refundedAfter = row.refundedKrw() + amountKrw;
    long feeAfter = cumulativeFeeShare(row.split(), refundedAfter);
    long feePart = feeAfter - row.refundedFeeKrw();
    long payablePart = amountKrw - feePart;
    if ("RELEASED".equals(row.status())) {
      poster.postOnce(
          "refund_reversal",
          refundId,
          releaseReversed(row.sellerId(), amountKrw, payablePart, feePart));
    }
    String status = refundedAfter == row.split().grossKrw() ? "REVERSED" : row.status();
    repository.applyRefund(sellerOrderId, payablePart, feePart, status);
    return true;
  }

  /**
   * Cancel of the whole open seller line, keyed by the seller order id. itemsGrossKrw is the open
   * items the returns module priced; the cancel refunds the buyer everything still captured, so the
   * reversal is the line's whole unrefunded gross, which adds the seller's shipping (BR-08).
   */
  @Transactional
  public boolean cancel(
      UUID sellerOrderId, long itemsGrossKrw, long recoveryKrw, long sellerRecoveryKrw) {
    SettlementRow row =
        repository
            .lockRow(sellerOrderId)
            .orElseThrow(() -> new IllegalStateException("no settlement line " + sellerOrderId));
    if ("REVERSED".equals(row.status())) {
      return false;
    }
    if (itemsGrossKrw <= 0 || itemsGrossKrw > row.remainingGrossKrw()) {
      throw new IllegalArgumentException("cancel exceeds unrefunded amount for " + sellerOrderId);
    }
    if (row.remainingGrossKrw() - itemsGrossKrw > repository.shippingKrw(sellerOrderId)) {
      // Only the shipping may sit outside the priced items; anything more means the returns math
      // and this line disagree, and reversing it would pay the buyer back what was never refunded.
      throw new IllegalStateException("cancel leaves more than shipping on " + sellerOrderId);
    }
    return reverse(
        sellerOrderId, sellerOrderId, row.remainingGrossKrw(), recoveryKrw, sellerRecoveryKrw);
  }

  /**
   * round(fee * refundedKrw / gross), HALF_UP, exact in long arithmetic. Gross is never zero here.
   */
  static long cumulativeFeeShare(FeeSplit split, long refundedKrw) {
    long gross = split.grossKrw();
    long doubledFeeShare = Math.multiplyExact(Math.multiplyExact(split.feeKrw(), refundedKrw), 2L);
    return Math.addExact(doubledFeeShare, gross) / Math.multiplyExact(gross, 2L);
  }
}
