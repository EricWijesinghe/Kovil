package com.kovil.order.internal;

import com.kovil.order.api.OrderEvents.SellerShipDeadlinePassed;
import com.kovil.order.api.OrderEvents.SellerShipDeadlineWarning;
import java.time.Duration;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Raises each deadline alert once: the seller gets D-1, the buyer gets a delay notice when overdue.
 */
@Service
class ShipDeadlineService {

  static final int SCAN_LIMIT = 500;

  private final ShipDeadlineRepository repo;
  private final ApplicationEventPublisher events;

  ShipDeadlineService(ShipDeadlineRepository repo, ApplicationEventPublisher events) {
    this.repo = repo;
    this.events = events;
  }

  @Transactional
  public void scan(Instant now) {
    // business-day deadline is never sooner than this many calendar days after payment
    Duration minDispatch = Duration.ofDays(TrackingAnomaly.DISPATCH_BUSINESS_DAYS);
    Instant paidBefore = now.minus(minDispatch.minus(ShipDeadline.WARN_BEFORE));
    for (var group : repo.openGroupsPaidBefore(paidBefore, SCAN_LIMIT)) {
      Instant dueAt = TrackingAnomaly.dispatchDeadline(group.paidAt());
      ShipDeadline.Kind kind = ShipDeadline.kindAt(dueAt, now);
      if (kind == null || !repo.recordAlert(group.sellerOrderId(), kind, now)) {
        continue;
      }
      if (kind == ShipDeadline.Kind.WARNING) {
        events.publishEvent(
            new SellerShipDeadlineWarning(group.sellerOrderId(), group.sellerId(), dueAt));
      } else {
        events.publishEvent(
            new SellerShipDeadlinePassed(
                group.orderId(), group.sellerOrderId(), group.sellerId(), group.buyerId(), dueAt));
      }
    }
  }
}
