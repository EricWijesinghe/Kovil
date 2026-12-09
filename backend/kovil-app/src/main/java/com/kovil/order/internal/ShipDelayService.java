package com.kovil.order.internal;

import com.kovil.order.api.OrderEvents.ShipmentDelayed;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Flags seller groups past the dispatch deadline and tells the buyer, once per group. */
@Service
class ShipDelayService {

  static final int BATCH_SIZE = 100;

  private final OrderRepository repo;
  private final ApplicationEventPublisher events;

  ShipDelayService(OrderRepository repo, ApplicationEventPublisher events) {
    this.repo = repo;
    this.events = events;
  }

  /**
   * @return how many seller groups were newly flagged in this run
   */
  @Transactional
  public int flagDue(Instant now) {
    List<OrderRepository.DelayedGroup> due =
        repo.claimShipDelays(
            now.minus(Duration.ofDays(TrackingAnomaly.DISPATCH_BUSINESS_DAYS)),
            now,
            BATCH_SIZE,
            paidAt -> !now.isBefore(TrackingAnomaly.dispatchDeadline(paidAt)));
    due.forEach(
        g -> events.publishEvent(new ShipmentDelayed(g.orderId(), g.sellerOrderId(), g.buyerId())));
    return due.size();
  }
}
