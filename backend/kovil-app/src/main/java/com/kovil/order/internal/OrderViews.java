package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.Order;
import com.kovil.order.api.OrderDtos.OrderItem;
import com.kovil.order.api.OrderDtos.OrderSummary;
import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.Shipment;
import com.kovil.order.internal.OrderRows.LineRow;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.payment.api.CancellationCertificate;
import com.kovil.payment.api.PaymentApi;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Maps order rows to wire shapes. Read-only. */
@Component
class OrderViews {

  private final OrderRepository repo;
  private final PaymentApi payments;

  OrderViews(OrderRepository repo, PaymentApi payments) {
    this.repo = repo;
    this.payments = payments;
  }

  Order detail(OrderRow o) {
    List<LineRow> lines = repo.lines(o.id());
    List<SellerOrder> sellers =
        repo.sellerOrders(o.id()).stream().map(s -> seller(s, lines)).toList();
    String approvalNo =
        payments.latestCancellation(o.id()).map(CancellationCertificate::approvalNo).orElse(null);
    return new Order(
        o.id(),
        o.orderNo(),
        o.status().name(),
        o.itemsKrw(),
        o.discountKrw(),
        o.shippingKrw(),
        o.totalKrw(),
        o.createdAt(),
        o.paidAt(),
        sellers,
        repo.cancelReason(o.id()).orElse(null),
        repo.cancelledAt(o.id()).orElse(null),
        approvalNo);
  }

  SellerOrder sellerView(SellerOrderRow s) {
    return seller(s, repo.lines(s.orderId()));
  }

  OrderSummary summary(OrderRow o) {
    return new OrderSummary(o.id(), o.orderNo(), o.status().name(), o.totalKrw(), o.createdAt());
  }

  private static SellerOrder seller(SellerOrderRow s, List<LineRow> lines) {
    List<OrderItem> items =
        lines.stream().filter(l -> l.sellerOrderId().equals(s.id())).map(OrderViews::item).toList();
    Shipment shipment =
        s.shippedAt() == null
            ? null
            : new Shipment(s.carrierCode(), s.trackingNo(), s.shippedAt(), s.deliveredAt());
    return new SellerOrder(
        s.id(),
        s.orderNo(),
        s.status().name(),
        s.subtotalKrw(),
        items,
        shipment,
        s.paidAt(),
        shipDeadline(s));
  }

  /** Dispatch deadline: paid time plus the dispatch window, while the group is still unshipped. */
  static Instant shipDeadline(SellerOrderRow s) {
    boolean open = s.shippedAt() == null && s.paidAt() != null;
    boolean fulfilable = s.status() == OrderState.PAID || s.status() == OrderState.PREPARING;
    return open && fulfilable ? TrackingAnomaly.dispatchDeadline(s.paidAt()) : null;
  }

  private static OrderItem item(LineRow l) {
    return new OrderItem(
        l.id(),
        l.skuPublicId(),
        l.productId(),
        l.title(),
        l.size(),
        l.color(),
        l.qty(),
        l.unitPriceKrw(),
        l.lineTotalKrw(),
        l.status().name(),
        l.shippedAt() == null
            ? null
            : new Shipment(l.carrierCode(), l.trackingNo(), l.shippedAt(), null));
  }

  /** Decodes a keyset cursor (the last row's UUID). Malformed input is a 422, not a 500. */
  static UUID afterId(String cursor) {
    String decoded = CursorCodec.decode(cursor);
    if (decoded == null) {
      return null;
    }
    try {
      return UUID.fromString(decoded);
    } catch (IllegalArgumentException e) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "Invalid cursor");
    }
  }
}
