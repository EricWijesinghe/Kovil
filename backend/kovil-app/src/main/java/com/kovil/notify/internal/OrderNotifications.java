package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderDelivered;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Service notices for order events. Each listener maps one event to a SERVICE notice for the buyer.
 * shortcut: orderNo carries the order id until the human-facing order number is passed in.
 */
@Component
class OrderNotifications {

  private final NotifyService notify;

  OrderNotifications(NotifyService notify) {
    this.notify = notify;
  }

  @EventListener
  void onOrderPlaced(OrderPlaced event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_PLACED,
        Map.of("orderNo", event.orderId().toString()));
  }

  @EventListener
  void onPaymentConfirmed(PaymentConfirmed event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.PAYMENT_CONFIRMED,
        Map.of(
            "orderNo", event.orderId().toString(),
            "amount", String.valueOf(event.amountKrw())));
  }

  @EventListener
  void onOrderShipped(OrderShipped event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_SHIPPED,
        Map.of(
            "orderNo", event.orderId().toString(),
            "trackingNo", event.trackingNo()));
  }

  @EventListener
  void onOrderDelivered(OrderDelivered event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_DELIVERED,
        Map.of("orderNo", event.orderId().toString()));
  }
}
