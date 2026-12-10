package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderDelivered;
import com.kovil.order.api.OrderEvents;
import com.kovil.order.api.OrderEvents.OrderCancelled;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.api.OrderEvents.ShipmentDelayed;
import com.kovil.order.api.OrderNumbers;
import com.kovil.order.api.PurchaseAutoConfirmed;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.payment.api.PaymentEvents.RefundCompleted;
import com.kovil.shared.carrier.CarrierNames;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Service notices for order events. Each handler maps one event to a SERVICE notice for the buyer.
 * Driven by SQS in worker profiles, or by {@link LocalOrderNotificationListener} when SQS is off.
 * Emails carry the human-facing order number; the id is used only if the order cannot be read.
 */
@Component
class OrderNotifications {

  private final NotifyService notify;
  private final OrderNumbers orderNumbers;

  OrderNotifications(NotifyService notify, OrderNumbers orderNumbers) {
    this.notify = notify;
    this.orderNumbers = orderNumbers;
  }

  private String orderNo(UUID orderId) {
    return orderNumbers.orderNoOf(orderId).orElse(orderId.toString());
  }

  void onOrderPlaced(OrderPlaced event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_PLACED,
        Map.of("orderNo", orderNo(event.orderId())));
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
            "orderNo", orderNo(event.orderId()),
            "amount", String.valueOf(event.amountKrw()),
            "method", Objects.toString(event.method(), "")));
  }

  void onOrderShipped(OrderShipped event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_SHIPPED,
        Map.of(
            "orderNo", orderNo(event.orderId()),
            "carrier", CarrierNames.englishName(event.carrierCode()),
            "trackingNo", event.trackingNo()));
  }

  void onShipmentDelayed(ShipmentDelayed event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SHIPPING_DELAYED,
        Map.of("orderNo", orderNo(event.orderId())));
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
        Map.of("orderNo", orderNo(event.orderId())));
  }

  void onRefundCompleted(RefundCompleted event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.REFUND_COMPLETED,
        Map.of("amount", String.valueOf(event.amountKrw())));
  }

  void onPurchaseAutoConfirmed(PurchaseAutoConfirmed event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.PURCHASE_AUTO_CONFIRMED,
        Map.of("orderNo", orderNo(event.orderId())));
  }

  void onOrderDelivered(OrderDelivered event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ORDER_DELIVERED,
        Map.of("orderNo", orderNo(event.orderId())));
  }
}
