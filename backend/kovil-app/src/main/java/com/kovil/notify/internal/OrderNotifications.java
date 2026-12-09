package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderDelivered;
import com.kovil.order.api.OrderEvents;
import com.kovil.order.api.OrderEvents.OrderCancelled;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.api.OrderEvents.ShipmentDelayed;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.payment.api.PaymentEvents.RefundCompleted;
import com.kovil.shared.carrier.CarrierNames;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Service notices for order events. Each handler maps one event to a SERVICE notice for the buyer.
 * Driven by SQS in worker profiles, or by {@link LocalOrderNotificationListener} when SQS is off.
 * shortcut: orderNo carries the order id until the human-facing order number is passed in.
 */
@Component
class OrderNotifications {

  private final NotifyService notify;

  OrderNotifications(NotifyService notify) {
    this.notify = notify;
  }

  void onOrderPlaced(OrderPlaced event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_PLACED,
        Map.of("orderNo", event.orderId().toString()));
  }

  /**
   * The payment-complete receipt. One per order: the unique index on notify_message dedupes
   * replays.
   */
  void onPaymentConfirmed(PaymentConfirmed event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_RECEIPT,
        Map.of(
            "orderNo", event.orderId().toString(),
            "amount", String.valueOf(event.amountKrw())));
  }

  void onOrderShipped(OrderShipped event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_SHIPPED,
        Map.of(
            "orderNo", event.orderId().toString(),
            "carrier", CarrierNames.englishName(event.carrierCode()),
            "trackingNo", event.trackingNo()));
  }

  void onShipmentDelayed(ShipmentDelayed event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SHIPPING_DELAYED,
        Map.of("orderNo", event.orderId().toString()));
  }

  /** Seller sold-out cancel. Other cancels stay silent here; their own notices cover them. */
  void onOrderCancelled(OrderCancelled event) {
    if (!OrderEvents.SOLD_OUT_REASON.equals(event.reason())) {
      return;
    }
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SOLD_OUT_CANCELLED,
        Map.of("orderNo", event.orderId().toString()));
  }

  void onRefundCompleted(RefundCompleted event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.REFUND_COMPLETED,
        Map.of("amount", String.valueOf(event.amountKrw())));
  }

  void onOrderDelivered(OrderDelivered event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_DELIVERED,
        Map.of("orderNo", event.orderId().toString()));
  }
}
