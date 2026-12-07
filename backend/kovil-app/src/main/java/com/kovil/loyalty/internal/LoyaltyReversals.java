package com.kovil.loyalty.internal;

import com.kovil.loyalty.api.LoyaltyApi.PointsReversal;
import com.kovil.order.api.OrderEvents;
import com.kovil.priceprotect.api.PriceProtectionEvents;
import com.kovil.settlement.api.SettlementInbound;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Reverses loyalty for cancelled and returned lines, in the publisher's transaction. Earned points
 * are clawed back pro rata to the returned share of the order's paid total; spent points are
 * restored by the same share. Cumulative clamps keep repeated returns and a final cancel from
 * double-counting.
 */
@Component
class LoyaltyReversals {

  private static final String ORDER_KEY = "order:";
  private static final String PRICE_PROTECTION_KEY = "pp:";

  private final LoyaltyLedger ledger;
  private final LoyaltyLedgerRepository repo;
  private final LoyaltyQueryRepository queries;

  LoyaltyReversals(
      LoyaltyLedger ledger, LoyaltyLedgerRepository repo, LoyaltyQueryRepository queries) {
    this.ledger = ledger;
    this.repo = repo;
    this.queries = queries;
  }

  @EventListener
  void onOrderCancelled(OrderEvents.OrderCancelled event) {
    Optional<LoyaltyQueryRepository.OrderFact> fact = queries.orderFact(event.orderId());
    // An order cancelled before payment has no fact: its checkout spend is restored in full.
    long paid = fact.map(LoyaltyQueryRepository.OrderFact::amountKrw).orElse(1L);
    long buyerId = fact.map(LoyaltyQueryRepository.OrderFact::buyerId).orElse(event.buyerId());
    reverse(buyerId, event.orderId(), paid, paid, "cancel");
  }

  @EventListener
  void onSellerOrderRefunded(SettlementInbound.SellerOrderRefunded event) {
    Optional<UUID> orderId = repo.orderIdOfSellerOrder(event.sellerOrderId());
    if (orderId.isEmpty()) {
      return;
    }
    queries
        .orderFact(orderId.get())
        .ifPresent(
            fact ->
                reverse(
                    fact.buyerId(),
                    orderId.get(),
                    fact.amountKrw(),
                    event.amountKrw(),
                    "return:" + event.refundId()));
  }

  /** Price-protection credit paid in points; a later return or cancel claws it back. */
  @EventListener
  void onPriceProtectionClaimed(PriceProtectionEvents.Claimed event) {
    ledger.earn(
        event.buyerId(),
        LoyaltyLedger.EARN_PRICE_PROTECTION,
        PRICE_PROTECTION_KEY + event.claimId(),
        event.creditKrw());
  }

  @EventListener
  void onPriceProtectionReversed(PriceProtectionEvents.Reversed event) {
    ledger.reverseEarned(
        event.buyerId(), PRICE_PROTECTION_KEY + event.claimId(), event.creditKrw());
  }

  /** Read-only twin of the reversal: same shares, nothing written. Zero for an unpaid order. */
  PointsReversal preview(long buyerId, UUID orderId, long returned) {
    Optional<LoyaltyQueryRepository.OrderFact> fact = queries.orderFact(orderId);
    if (fact.isEmpty() || returned <= 0) {
      return new PointsReversal(0L, 0L);
    }
    Shares shares = shares(buyerId, orderId, fact.get().amountKrw(), returned);
    return new PointsReversal(shares.earn(), shares.spend());
  }

  private void reverse(long buyerId, UUID orderId, long paid, long returned, String tag) {
    String prefix = ORDER_KEY + orderId + ":";
    Shares shares = shares(buyerId, orderId, paid, returned);
    if (shares.earn() > 0) {
      ledger.reverseEarned(buyerId, prefix + tag, shares.earn());
    }
    if (shares.spend() > 0) {
      ledger.restoreSpent(buyerId, prefix + tag, shares.spend());
    }
  }

  /** Points to claw back (earn) and restore (spend) now, net of what earlier reversals took. */
  private Shares shares(long buyerId, UUID orderId, long paid, long returned) {
    String orderKey = ORDER_KEY + orderId;
    String prefix = orderKey + ":";
    long earned = repo.journalPoints(buyerId, LoyaltyLedger.EARN_PURCHASE, orderKey);
    long spent = repo.journalPoints(buyerId, LoyaltyLedger.SPEND_CHECKOUT, orderKey);
    long earn =
        Math.max(
            0L,
            Math.min(
                earned - repo.journalPointsWithPrefix(buyerId, LoyaltyLedger.REVERSE_EARN, prefix),
                share(earned, returned, paid)));
    long spend =
        Math.max(
            0L,
            Math.min(
                spent - repo.journalPointsWithPrefix(buyerId, LoyaltyLedger.RESTORE_SPEND, prefix),
                share(spent, returned, paid)));
    return new Shares(earn, spend);
  }

  private record Shares(long earn, long spend) {}

  /**
   * round(points * returned / paid), HALF_UP, exact in long arithmetic. paid is never zero here.
   */
  static long share(long points, long returned, long paid) {
    long doubled = Math.multiplyExact(Math.multiplyExact(points, returned), 2L);
    return Math.addExact(doubled, paid) / Math.multiplyExact(paid, 2L);
  }
}
