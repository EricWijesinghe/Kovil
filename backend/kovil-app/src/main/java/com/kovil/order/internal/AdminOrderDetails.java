package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.AdminOrderDetail;
import com.kovil.order.api.OrderDtos.OrderStatusEvent;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.payment.api.OrderPaymentSummary;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Builds the staff order detail. The timeline is read from the timestamps the order already keeps.
 */
final class AdminOrderDetails {

  private AdminOrderDetails() {}

  static AdminOrderDetail of(
      OrderRow order,
      UUID buyerPublicId,
      List<SellerOrderRow> sellers,
      List<OrderPaymentSummary> payments) {
    long refunded = payments.stream().mapToLong(OrderPaymentSummary::refundedKrw).sum();
    return new AdminOrderDetail(
        order.id(),
        order.orderNo(),
        order.status().name(),
        order.itemsKrw(),
        order.discountKrw(),
        order.shippingKrw(),
        order.totalKrw(),
        buyerPublicId,
        order.createdAt(),
        order.paidAt(),
        payments,
        refunded,
        history(order, sellers, payments));
  }

  /** Created, paid, first shipment and each payment cancel, oldest first. */
  static List<OrderStatusEvent> history(
      OrderRow order, List<SellerOrderRow> sellers, List<OrderPaymentSummary> payments) {
    List<OrderStatusEvent> events = new ArrayList<>();
    events.add(new OrderStatusEvent("PENDING_PAYMENT", order.createdAt()));
    if (order.paidAt() != null) {
      events.add(new OrderStatusEvent("PAID", order.paidAt()));
    }
    sellers.stream()
        .map(SellerOrderRow::shippedAt)
        .filter(at -> at != null)
        .min(Comparator.naturalOrder())
        .ifPresent(at -> events.add(new OrderStatusEvent("SHIPPED", at)));
    payments.stream()
        .map(OrderPaymentSummary::canceledAt)
        .filter(at -> at != null)
        .map(at -> new OrderStatusEvent("REFUNDED", at))
        .forEach(events::add);
    events.sort(Comparator.comparing(OrderStatusEvent::at));
    return List.copyOf(events);
  }
}
