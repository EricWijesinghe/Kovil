package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.LedgerJournals.paymentConfirmed;

import com.kovil.settlement.internal.SellerLineFees.PolicyAmount;
import com.kovil.settlement.internal.SellerLineFees.Quote;
import com.kovil.settlement.internal.SettlementRepository.CategoryAmount;
import com.kovil.settlement.internal.SettlementRepository.SellerOrderLine;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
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

  /**
   * Buyer funds to PG clearing; each seller order becomes a pending settlement line. Sale amount =
   * items + that seller's shipping before coupon and points (plan 2.9); commission by category,
   * payment fee by the payment's method, both snapshotted on the line (BR-02, BR-03, BR-04).
   */
  @Transactional
  public void onPaymentConfirmed(UUID orderId, UUID paymentId, long amountKrw) {
    List<SellerOrderLine> lines = repository.sellerOrders(orderId);
    if (lines.isEmpty()) {
      // Fail loudly so the event is retried; a silent skip would lose the payable.
      throw new IllegalStateException("no seller orders for order " + orderId);
    }
    Instant at = clock.instant();
    Map<UUID, List<CategoryAmount>> items =
        repository.itemsByCategory(orderId).stream()
            .collect(Collectors.groupingBy(CategoryAmount::sellerOrderId));
    Map<Long, FeePolicy> byCategory = new HashMap<>();
    int pgFeeBp = pgFeeBp(paymentId, at);
    long grossSum = 0L;
    for (SellerOrderLine line : lines) {
      List<PolicyAmount> priced =
          items.getOrDefault(line.sellerOrderId(), List.of()).stream()
              .map(c -> new PolicyAmount(policyFor(c.categoryId(), at, byCategory), c.amountKrw()))
              .toList();
      Quote quote = SellerLineFees.quote(priced, line.subtotalKrw(), line.shippingKrw(), pgFeeBp);
      repository.insertPending(
          line.sellerOrderId(), orderId, line.sellerId(), quote.snapshot(), quote.split());
      grossSum = Math.addExact(grossSum, quote.split().grossKrw());
    }
    poster.postOnce("payment_confirmed", paymentId, paymentConfirmed(amountKrw, grossSum));
  }

  private FeePolicy policyFor(Long categoryId, Instant at, Map<Long, FeePolicy> cache) {
    if (categoryId == null) {
      return policies.current(null, at);
    }
    return cache.computeIfAbsent(categoryId, id -> policies.current(id, at));
  }

  /** The payment method's rate; the default policy's rate when the method has none. */
  private int pgFeeBp(UUID paymentId, Instant at) {
    Optional<Integer> methodBp =
        repository
            .paidWith(paymentId)
            .flatMap(p -> PgFeeMethod.classify(p.method(), p.cardBrand(), p.domesticCard()))
            .flatMap(method -> policies.paymentMethodBp(method, at));
    if (methodBp.isPresent()) {
      return methodBp.get();
    }
    int fallback = policies.current(null, at).pgPassThroughBp();
    LOG.warn("payment fee falls back to default rate paymentId={} bp={}", paymentId, fallback);
    return fallback;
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
   * Cancel of one open seller line. Coupon recovery and seller share come from the returns module,
   * which runs the same refund math as a partial return (ADR-MRP-1 rev.1); grossKrw covers the open
   * items only, so the posting also reverses the line's unrefunded shipping, which the cancel pays
   * back too. A failure propagates and rolls the cancel back, so the ledger and the refund never
   * disagree.
   */
  public void onSellerOrderCancelled(
      UUID sellerOrderId, long grossKrw, long recoveryKrw, long sellerRecoveryKrw) {
    posting.cancel(sellerOrderId, grossKrw, recoveryKrw, sellerRecoveryKrw);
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
