package com.kovil.order.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Releases stock of unpaid orders whose 15-minute hold has passed. Each order is its own tx. A
 * failing order is logged and retried on the next tick, so it cannot block the orders behind it.
 */
@Component
class ReservationExpiryJob {

  static final int BATCH_SIZE = 100;
  static final long SCAN_INTERVAL_MS = 60_000L;

  private static final Logger LOG = LoggerFactory.getLogger(ReservationExpiryJob.class);

  private final OrderRepository repo;
  private final OrderService orders;

  ReservationExpiryJob(OrderRepository repo, OrderService orders) {
    this.repo = repo;
    this.orders = orders;
  }

  @HeartbeatJob("reservation-expiry")
  @Scheduled(fixedDelay = SCAN_INTERVAL_MS)
  void expireHolds() {
    for (UUID orderId : repo.expiredPending(BATCH_SIZE)) {
      expireOne(orderId);
    }
  }

  private void expireOne(UUID orderId) {
    try {
      orders.expireIfPending(orderId);
    } catch (RuntimeException ex) {
      LOG.error("order hold expiry failed orderId={}", orderId, ex);
    }
  }
}
