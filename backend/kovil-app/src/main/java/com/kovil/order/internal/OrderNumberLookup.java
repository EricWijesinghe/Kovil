package com.kovil.order.internal;

import com.kovil.order.api.OrderNumbers;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class OrderNumberLookup implements OrderNumbers {

  private final OrderRepository repo;

  OrderNumberLookup(OrderRepository repo) {
    this.repo = repo;
  }

  @Override
  public Optional<String> orderNoOf(UUID orderId) {
    return repo.findOrder(orderId).map(OrderRows.OrderRow::orderNo);
  }
}
