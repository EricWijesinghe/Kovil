package com.kovil.order.internal;

import com.kovil.order.api.OrderStatusApi;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class OrderStatusRollup implements OrderStatusApi {

  private final OrderRepository repo;

  OrderStatusRollup(OrderRepository repo) {
    this.repo = repo;
  }

  @Override
  @Transactional
  public void syncAggregate(UUID orderId) {
    repo.syncAggregate(orderId);
  }

  @Override
  @Transactional
  public void syncAfterReturn(UUID orderId, UUID sellerOrderId) {
    lockForReturn(orderId);
    SellerOrderRow group =
        repo.lockSellerOrderById(sellerOrderId)
            .orElseThrow(() -> new IllegalStateException("seller order " + sellerOrderId));
    if (!group.status().canMoveTo(OrderState.REFUNDED)
        || !repo.sellerOrderFullyReturned(sellerOrderId)) {
      return;
    }
    repo.updateSellerOrderStatus(sellerOrderId, group.status().moveTo(OrderState.REFUNDED));
    repo.syncAggregate(group.orderId());
  }

  @Override
  @Transactional
  public void lockForReturn(UUID orderId) {
    repo.lockOrder(orderId).orElseThrow(() -> new IllegalStateException("order " + orderId));
  }
}
