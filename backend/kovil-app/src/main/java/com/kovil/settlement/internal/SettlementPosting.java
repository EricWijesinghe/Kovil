package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.LedgerJournals.orderReleased;
import static com.kovil.settlement.internal.LedgerJournals.refundIssued;
import static com.kovil.settlement.internal.LedgerJournals.releaseReversed;

import com.kovil.settlement.internal.SettlementRepository.SettlementRow;
import java.time.Clock;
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
    poster.postOnce("order_confirmed", sellerOrderId, orderReleased(row.sellerId(), row.split()));
    repository.markReleased(sellerOrderId, clock.instant());
    return true;
  }

  /**
   * Full refund of one seller order. If already released, the release is reversed first so the
   * seller payable is clawed back. Partial refunds are not modelled yet (P5 E07).
   */
  @Transactional
  public boolean reverse(UUID refundId, UUID sellerOrderId, long amountKrw) {
    SettlementRow row =
        repository
            .lockRow(sellerOrderId)
            .orElseThrow(() -> new IllegalStateException("no settlement line " + sellerOrderId));
    if ("REVERSED".equals(row.status())) {
      return false;
    }
    if (row.split().grossKrw() != amountKrw) {
      throw new IllegalArgumentException("partial refund not supported for " + sellerOrderId);
    }
    if ("RELEASED".equals(row.status())) {
      poster.postOnce(
          "refund_reversal", sellerOrderId, releaseReversed(row.sellerId(), row.split()));
    }
    poster.postOnce("refund_issued", refundId, refundIssued(amountKrw));
    repository.markReversed(sellerOrderId);
    return true;
  }
}
