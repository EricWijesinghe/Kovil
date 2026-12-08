package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PAID;
import static com.kovil.order.internal.OrderState.PENDING_PAYMENT;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderEvents.OrderPaid;
import com.kovil.order.api.OrderEvents.SellerOrdersPaid;
import com.kovil.order.api.OrderPaymentApi;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.promo.api.PromoApi;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Payment-facing transitions. Each one takes the order row lock, so expiry and payment serialize.
 */
@Service
class OrderPaymentService implements OrderPaymentApi {

  static final String STOCK_CONFLICT_REASON = "STOCK_CONFLICT";

  private final OrderRepository repo;
  private final OrderService orders;
  private final InventoryApi inventory;
  private final ApplicationEventPublisher events;
  private final PromoApi promo;
  private final TimeDealApi timeDeals;
  private final Clock clock;

  OrderPaymentService(
      OrderRepository repo,
      OrderService orders,
      InventoryApi inventory,
      ApplicationEventPublisher events,
      PromoApi promo,
      TimeDealApi timeDeals,
      Clock clock) {
    this.repo = repo;
    this.orders = orders;
    this.inventory = inventory;
    this.events = events;
    this.promo = promo;
    this.timeDeals = timeDeals;
    this.clock = clock;
  }

  @Override
  @Transactional(readOnly = true)
  public OptionalLong payableAmount(UUID orderId, long buyerId) {
    return repo.findOrder(orderId)
        .filter(o -> o.buyerId() == buyerId && o.status() == PENDING_PAYMENT)
        .filter(o -> o.reservationExpiresAt().isAfter(clock.instant()))
        .map(o -> OptionalLong.of(o.totalKrw()))
        .orElse(OptionalLong.empty());
  }

  @Override
  @Transactional
  public boolean markPaid(UUID orderId) {
    OrderRow order = repo.lockOrder(orderId).orElse(null);
    if (order == null || order.status() != PENDING_PAYMENT) {
      return false;
    }
    if (!order.reservationExpiresAt().isAfter(clock.instant())) {
      orders.cancelOrder(order, OrderService.TIMEOUT_REASON);
      return false;
    }
    if (!inventory.commit(orderId)) {
      // Money is captured but the stock is gone: cancel now so the refund runs in this transaction.
      orders.cancelOrder(order, STOCK_CONFLICT_REASON);
      return false;
    }
    promo.commit(orderId);
    timeDeals.confirm(orderId);
    repo.updateOrderStatus(orderId, PAID, null);
    List<Long> sellerIds = new ArrayList<>();
    for (SellerOrderRow group : repo.sellerOrders(orderId)) {
      repo.updateSellerOrderStatus(group.id(), PAID);
      sellerIds.add(group.sellerId());
    }
    events.publishEvent(new OrderPaid(orderId, order.buyerId(), order.totalKrw()));
    events.publishEvent(new SellerOrdersPaid(orderId, List.copyOf(sellerIds)));
    return true;
  }

  @Override
  @Transactional
  public void markPaymentFailed(UUID orderId) {
    repo.lockOrder(orderId)
        .filter(o -> o.status() == PENDING_PAYMENT)
        .ifPresent(o -> orders.cancelOrder(o, "PAYMENT_FAILED"));
  }
}
