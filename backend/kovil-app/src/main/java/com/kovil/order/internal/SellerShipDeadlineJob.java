package com.kovil.order.internal;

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
  // Two business days span at most four calendar days (Friday payment, Tuesday deadline).
  static final Duration MIN_DISPATCH = Duration.ofDays(TrackingAnomaly.DISPATCH_BUSINESS_DAYS);
  static final Duration MAX_DISPATCH = Duration.ofDays(TrackingAnomaly.DISPATCH_BUSINESS_DAYS + 2L);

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
    Instant leadEnd = now.plus(REMINDER_LEAD);
    // Business-day deadlines are not a fixed offset: scan the widest paid window, then filter.
    List<DispatchDueRow> due =
        repo.dispatchDue(now.minus(MAX_DISPATCH), leadEnd.minus(MIN_DISPATCH), BATCH_SIZE);
    for (DispatchDueRow row : due) {
      Instant deadline = TrackingAnomaly.dispatchDeadline(row.paidAt());
      if (!deadline.isAfter(now) || deadline.isAfter(leadEnd)) {
        continue;
      }
      events.publishEvent(
          new SellerShipDeadlineNear(
              row.sellerId(), row.sellerOrderId(), row.orderNo(), row.productTitle(), deadline));
    }
  }
}
