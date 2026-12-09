package com.kovil.order.internal;

import com.kovil.order.api.OrderStatusApi;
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
}
