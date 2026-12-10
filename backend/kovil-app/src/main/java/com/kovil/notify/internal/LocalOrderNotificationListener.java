package com.kovil.notify.internal;

import com.kovil.order.api.OrderDelivered;
import com.kovil.order.api.OrderEvents.OrderCancelled;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.api.OrderEvents.ShipmentDelayed;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.payment.api.PaymentEvents.RefundCompleted;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** In-process path, used only when SQS fan-out is off (local profile). */
@Component
@ConditionalOnProperty(
    name = "kovil.events.sqs.enabled",
    havingValue = "false",
    matchIfMissing = true)
class LocalOrderNotificationListener {

  private final OrderNotifications notices;

  LocalOrderNotificationListener(OrderNotifications notices) {
    this.notices = notices;
  }

  @EventListener
  void onOrderPlaced(OrderPlaced event) {
    notices.onOrderPlaced(event);
  }

  @EventListener
  void onPaymentConfirmed(PaymentConfirmed event) {
    notices.onPaymentConfirmed(event);
  }

  @EventListener
  void onOrderShipped(OrderShipped event) {
    notices.onOrderShipped(event);
  }

  @EventListener
  void onOrderDelivered(OrderDelivered event) {
    notices.onOrderDelivered(event);
  }

  @EventListener
  void onRefundCompleted(RefundCompleted event) {
    notices.onRefundCompleted(event);
  }

  @EventListener
  void onShipmentDelayed(ShipmentDelayed event) {
    notices.onShipmentDelayed(event);
  }

  @EventListener
  void onOrderCancelled(OrderCancelled event) {
    notices.onOrderCancelled(event);
  }
}
