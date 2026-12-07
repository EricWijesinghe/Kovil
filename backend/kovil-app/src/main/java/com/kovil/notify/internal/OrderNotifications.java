package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Service notices for order events. shortcut: only ORDER_PLACED is wired; PaymentConfirmed,
 * OrderShipped, OrderDelivered and ReturnStatus carry no buyer id, so they need the buyer added to
 * their events (or a lookup) before a listener can enqueue for them.
 */
@Component
class OrderNotifications {

  private final NotifyService notify;

  OrderNotifications(NotifyService notify) {
    this.notify = notify;
  }

  @EventListener
  void onOrderPlaced(OrderPlaced event) {
    // shortcut: orderNo carries the order id until the human-facing order number is passed in.
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_PLACED,
        Map.of("orderNo", event.orderId().toString()));
  }
}
