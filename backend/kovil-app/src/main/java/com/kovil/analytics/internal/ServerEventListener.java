package com.kovil.analytics.internal;

import com.kovil.order.api.OrderEvents.OrderPaid;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Server-side funnel steps from order events. Runs in the publishing transaction (notify
 * convention); one row per event, and no client identifiers, so it needs no consent.
 */
@Component
class ServerEventListener {

  private final EventRepository events;

  ServerEventListener(EventRepository events) {
    this.events = events;
  }

  @EventListener
  void onOrderPlaced(OrderPlaced event) {
    events.insertServer(EventType.CHECKOUT_START, event.orderId(), event.totalKrw());
  }

  @EventListener
  void onOrderPaid(OrderPaid event) {
    events.insertServer(EventType.PURCHASE, event.orderId(), event.totalKrw());
  }
}
