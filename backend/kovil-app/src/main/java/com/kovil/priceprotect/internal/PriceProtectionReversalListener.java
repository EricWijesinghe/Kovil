package com.kovil.priceprotect.internal;

import com.kovil.order.api.OrderEvents;
import com.kovil.priceprotect.api.PriceProtectionEvents;
import com.kovil.settlement.api.SettlementInbound;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * A return or cancel takes back the price-protection credit on the affected lines. Each reversed
 * claim publishes the loyalty and settlement reversals in the same transaction.
 */
@Component
class PriceProtectionReversalListener {

  private final PriceProtectionRepository repo;
  private final ApplicationEventPublisher events;

  PriceProtectionReversalListener(
      PriceProtectionRepository repo, ApplicationEventPublisher events) {
    this.repo = repo;
    this.events = events;
  }

  @EventListener
  void onSellerOrderRefunded(SettlementInbound.SellerOrderRefunded event) {
    publish(repo.reverseClaims(event.sellerOrderId(), null));
  }

  @EventListener
  void onOrderCancelled(OrderEvents.OrderCancelled event) {
    publish(repo.reverseClaims(null, event.orderId()));
  }

  private void publish(List<PriceProtectionRepository.Claim> claims) {
    for (PriceProtectionRepository.Claim claim : claims) {
      events.publishEvent(
          new PriceProtectionEvents.Reversed(claim.id(), claim.buyerId(), claim.creditKrw()));
      events.publishEvent(
          new SettlementInbound.MarketingExpenseReversed(claim.id(), claim.creditKrw()));
    }
  }
}
