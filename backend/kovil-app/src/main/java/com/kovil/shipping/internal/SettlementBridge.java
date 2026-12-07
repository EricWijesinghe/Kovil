package com.kovil.shipping.internal;

import com.kovil.settlement.api.SettlementInbound;
import com.kovil.shipping.api.OrderDelivered;
import com.kovil.shipping.api.PurchaseConfirmed;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Translates shipping events into the settlement inbound records, so the payable hold and release
 * run in the same transaction. Kept here so settlement does not depend on shipping.
 */
@Component
class SettlementBridge {

  private final ApplicationEventPublisher events;

  SettlementBridge(ApplicationEventPublisher events) {
    this.events = events;
  }

  @EventListener
  void onDelivered(OrderDelivered event) {
    events.publishEvent(
        new SettlementInbound.OrderDelivered(event.sellerOrderId(), event.deliveredAt()));
  }

  @EventListener
  void onConfirmed(PurchaseConfirmed event) {
    events.publishEvent(
        new SettlementInbound.OrderConfirmed(event.sellerOrderId(), event.confirmedAt()));
  }
}
