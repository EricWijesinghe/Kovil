package com.kovil.returns.internal;

import com.kovil.order.api.OrderEvents;
import com.kovil.returns.api.ReturnQuoteView.SellerSplit;
import com.kovil.settlement.api.SettlementInbound;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Cancel of a paid order gives back captured minus refunded (payment), and settlement reverses each
 * open seller line by the same split a partial return would use. Runs in the cancel's transaction.
 */
@Component
class ReturnCancelListener {

  private final ReturnQuoteService quotes;
  private final ReturnQuoteRepository repo;
  private final ApplicationEventPublisher events;

  ReturnCancelListener(
      ReturnQuoteService quotes, ReturnQuoteRepository repo, ApplicationEventPublisher events) {
    this.quotes = quotes;
    this.repo = repo;
    this.events = events;
  }

  @EventListener
  void onOrderCancelled(OrderEvents.OrderCancelled event) {
    if (!repo.paid(event.orderId())) {
      return; // never captured: nothing to reverse in settlement
    }
    for (SellerSplit split : quotes.cancelSplits(event.orderId())) {
      events.publishEvent(
          new SettlementInbound.SellerOrderCancelled(
              split.sellerOrderId(),
              split.grossKrw(),
              split.recoveryKrw(),
              split.sellerRecoveryKrw()));
    }
  }
}
