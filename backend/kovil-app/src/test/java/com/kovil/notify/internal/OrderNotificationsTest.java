package com.kovil.notify.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrderNotificationsTest {

  private static final long BUYER = 7L;
  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000001");
  private final NotifyService notify = mock(NotifyService.class);
  private final OrderNumbers orderNumbers = mock(OrderNumbers.class);
  private final OrderNotifications listener = new OrderNotifications(notify, orderNumbers);

  @BeforeEach
  void orderNumber() {
    when(orderNumbers.orderNoOf(ORDER)).thenReturn(Optional.of("KV-20261208-0001"));
  }

  @Test
  void orderPlacedQueuesServiceNotice() {
    listener.onOrderPlaced(new OrderPlaced(ORDER, BUYER, 1000L, Instant.EPOCH));

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.ORDER_PLACED),
            eq(Map.of("orderNo", "KV-20261208-0001")));
  }

  @Test
  void paymentConfirmedQueuesReceipt() {
    listener.onPaymentConfirmed(
        new PaymentConfirmed(ORDER, UUID.randomUUID(), 15_000L, "CARD", BUYER));

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.ORDER_RECEIPT),
            eq(Map.of("orderNo", "KV-20261208-0001", "amount", "15000", "method", "CARD")));
  }

  @Test
  void orderNumberFallsBackToIdWhenUnknown() {
    when(orderNumbers.orderNoOf(ORDER)).thenReturn(Optional.empty());
    listener.onOrderPlaced(new OrderPlaced(ORDER, BUYER, 1000L, Instant.EPOCH));

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.ORDER_PLACED),
            eq(Map.of("orderNo", ORDER.toString())));
  }

  @Test
  void autoConfirmedPurchaseTellsBuyerOnce() {
    listener.onPurchaseAutoConfirmed(new PurchaseAutoConfirmed(ORDER, UUID.randomUUID(), BUYER));

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.PURCHASE_AUTO_CONFIRMED),
            eq(Map.of("orderNo", "KV-20261208-0001")));
  }

  @Test
  void orderShippedQueuesTrackingNotice() {
    listener.onOrderShipped(
        new OrderShipped(ORDER, UUID.randomUUID(), "CJ_LOGISTICS", "1234567890", BUYER));

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.ORDER_SHIPPED),
            eq(
                Map.of(
                    "orderNo",
                    "KV-20261208-0001",
                    "carrier",
                    "CJ Logistics",
                    "trackingNo",
                    "1234567890")));
  }

  @Test
  void shipmentDelayedQueuesDelayNoticeOnce() {
    listener.onShipmentDelayed(new ShipmentDelayed(ORDER, UUID.randomUUID(), BUYER));

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.SHIPPING_DELAYED),
            eq(Map.of("orderNo", "KV-20261208-0001")));
  }

  @Test
  void soldOutCancelQueuesRefundNotice() {
    listener.onOrderCancelled(new OrderCancelled(ORDER, BUYER, OrderEvents.SOLD_OUT_REASON));

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.SOLD_OUT_CANCELLED),
            eq(Map.of("orderNo", "KV-20261208-0001")));
  }

  @Test
  void buyerCancelDoesNotQueueSoldOutNotice() {
    listener.onOrderCancelled(new OrderCancelled(ORDER, BUYER, "BUYER_CHANGED_MIND"));

    verify(notify, never()).enqueue(anyLong(), any(), eq(TemplateKey.SOLD_OUT_CANCELLED), any());
  }

  @Test
  void refundCompletedQueuesAmountNotice() {
    listener.onRefundCompleted(
        new RefundCompleted(UUID.randomUUID(), UUID.randomUUID(), BUYER, 9_000L));

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.REFUND_COMPLETED),
            eq(Map.of("amount", "9000")));
  }

  @Test
  void orderDeliveredQueuesServiceNotice() {
    listener.onOrderDelivered(new OrderDelivered(ORDER, UUID.randomUUID(), Instant.EPOCH, BUYER));

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.ORDER_DELIVERED),
            eq(Map.of("orderNo", "KV-20261208-0001")));
  }
}
