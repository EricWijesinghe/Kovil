package com.kovil.order.internal;

import static com.kovil.order.internal.TrackingAnomaly.DISPATCH_DEADLINE;

import com.kovil.order.api.OrderEvents.SellerShipDeadlineNear;
import com.kovil.order.internal.OrderRows.DispatchDueRow;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Publishes a reminder for each unshipped seller group whose dispatch deadline falls within the
 * next 24 hours. Notify dedupes per group, so a group is reminded once however often this scans.
 */
@Component
class SellerShipDeadlineJob {

  static final int BATCH_SIZE = 200;
  static final long SCAN_INTERVAL_MS = 300_000L;
  static final Duration REMINDER_LEAD = Duration.ofHours(24);

  private final OrderRepository repo;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  SellerShipDeadlineJob(OrderRepository repo, ApplicationEventPublisher events, Clock clock) {
    this.repo = repo;
    this.events = events;
    this.clock = clock;
  }

  @HeartbeatJob("seller-ship-deadline")
  @Scheduled(fixedDelay = SCAN_INTERVAL_MS)
  void remind() {
    Instant now = clock.instant();
    // deadline = paidAt + DISPATCH_DEADLINE, so the window in paid time is shifted by it.
    Instant after = now.minus(DISPATCH_DEADLINE);
    Instant atOrBefore = now.plus(REMINDER_LEAD).minus(DISPATCH_DEADLINE);
    List<DispatchDueRow> due = repo.dispatchDue(after, atOrBefore, BATCH_SIZE);
    for (DispatchDueRow row : due) {
      events.publishEvent(
          new SellerShipDeadlineNear(
              row.sellerId(),
              row.sellerOrderId(),
              row.orderNo(),
              row.productTitle(),
              row.paidAt().plus(DISPATCH_DEADLINE)));
    }
  }
}
