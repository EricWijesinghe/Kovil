package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.LedgerJournals.paymentConfirmed;

import com.kovil.settlement.internal.SettlementRepository.SellerOrderLine;
import com.kovil.settlement.internal.SettlementRepository.SettlementRow;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Entry points for settlement events. Release and reversal postings live in SettlementPosting. */
@Service
public class SettlementService {

  private static final Logger LOG = LoggerFactory.getLogger(SettlementService.class);

  /**
   * Assumption (ADR-032): payable is due D+7 after delivery, before the return window is modelled.
   */
  static final Duration DELIVERY_HOLD = Duration.ofDays(7);

  static final int RELEASE_BATCH = 500;

  private final SettlementRepository repository;
  private final FeePolicyRepository policies;
  private final LedgerPoster poster;
  private final SettlementPosting posting;
  private final Clock clock;

  SettlementService(
      SettlementRepository repository,
      FeePolicyRepository policies,
      LedgerPoster poster,
      SettlementPosting posting,
      Clock clock) {
    this.repository = repository;
    this.policies = policies;
    this.poster = poster;
    this.posting = posting;
    this.clock = clock;
  }

  /** Buyer funds to PG clearing; each seller order becomes a pending settlement line. */
  @Transactional
  public void onPaymentConfirmed(UUID orderId, UUID paymentId, long amountKrw) {
    List<SellerOrderLine> lines = repository.sellerOrders(orderId);
    if (lines.isEmpty()) {
      // Fail loudly so the event is retried; a silent skip would lose the payable.
      throw new IllegalStateException("no seller orders for order " + orderId);
    }
    FeePolicy policy = policies.current(null, clock.instant());
    long grossSum = 0L;
    for (SellerOrderLine line : lines) {
      FeeSplit split = FeeCalculator.split(line.subtotalKrw(), policy);
      repository.insertPending(line.sellerOrderId(), orderId, line.sellerId(), policy, split);
      grossSum = Math.addExact(grossSum, line.subtotalKrw());
    }
    poster.postOnce("payment_confirmed", paymentId, paymentConfirmed(amountKrw, grossSum));
  }

  /** 구매확정: the buyer confirmed, so the payable releases now. */
  public void onOrderConfirmed(UUID sellerOrderId) {
    posting.release(sellerOrderId);
  }

  public void onOrderDelivered(UUID sellerOrderId, Instant deliveredAt) {
    repository.scheduleRelease(sellerOrderId, deliveredAt.plus(DELIVERY_HOLD));
  }

  /**
   * Releases every payable whose hold has elapsed. Each row commits in its own transaction; a row
   * that fails is logged and retried next sweep, so one bad row cannot block the batch behind it.
   */
  public int releaseDue(Instant now) {
    List<UUID> due = repository.dueIds(now, RELEASE_BATCH);
    due.forEach(this::releaseOne);
    return due.size();
  }

  private void releaseOne(UUID sellerOrderId) {
    try {
      posting.release(sellerOrderId);
    } catch (RuntimeException ex) {
      LOG.error("settlement release failed sellerOrderId={}", sellerOrderId, ex);
    }
  }

  public void onSellerOrderRefunded(
      UUID refundId, UUID sellerOrderId, long amountKrw, long recoveryKrw, long sellerRecoveryKrw) {
    posting.reverse(refundId, sellerOrderId, amountKrw, recoveryKrw, sellerRecoveryKrw);
  }

  /**
   * An order cancel refunds whatever the buyer still has captured, so every open line gives back
   * its unrefunded gross. Keyed by the seller order id, which no return refund shares. A failure
   * here propagates and rolls the cancel back, so the ledger and the refund never disagree.
   */
  public void onOrderCancelled(UUID orderId) {
    for (SettlementRow line : repository.openLines(orderId)) {
      posting.reverse(line.sellerOrderId(), line.sellerOrderId(), line.remainingGrossKrw());
    }
  }

  /** Price-protection credit: platform marketing expense against the points liability. */
  public void onMarketingExpense(UUID sourceId, long amountKrw) {
    poster.postOnce(
        "price_protection_credit", sourceId, LedgerJournals.marketingExpense(amountKrw));
  }

  public void onMarketingExpenseReversed(UUID sourceId, long amountKrw) {
    poster.postOnce(
        "price_protection_reversal", sourceId, LedgerJournals.marketingExpenseReversed(amountKrw));
  }
}
