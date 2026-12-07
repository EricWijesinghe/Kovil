package com.kovil.order.internal;

import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Releases stock of unpaid orders whose 15-minute hold has passed. Each order is its own tx. */
@Component
class ReservationExpiryJob {

  static final int BATCH_SIZE = 100;
  static final long SCAN_INTERVAL_MS = 60_000L;

  private final OrderRepository repo;
  private final OrderService orders;

  ReservationExpiryJob(OrderRepository repo, OrderService orders) {
    this.repo = repo;
    this.orders = orders;
  }

  @Scheduled(fixedDelay = SCAN_INTERVAL_MS)
  void expireHolds() {
    for (UUID orderId : repo.expiredPending(BATCH_SIZE)) {
      orders.expireIfPending(orderId);
    }
  }
}
