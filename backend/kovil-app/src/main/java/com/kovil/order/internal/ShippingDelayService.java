package com.kovil.order.internal;

import com.kovil.order.api.OrderEvents.ShippingDelayed;
import com.kovil.order.internal.OrderRows.OverdueSplit;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records a shipping delay once per seller split and publishes the buyer notice (C-49). */
@Service
class ShippingDelayService {

  static final int BATCH_SIZE = 100;

  private final OrderRepository repo;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  ShippingDelayService(OrderRepository repo, ApplicationEventPublisher events, Clock clock) {
    this.repo = repo;
    this.events = events;
    this.clock = clock;
  }

  /** Splits past the dispatch deadline at {@code now}, oldest first. */
  List<OverdueSplit> overdue() {
    return repo.dispatchOverdue(cutoff(clock.instant()), BATCH_SIZE);
  }

  /** Returns true when this call recorded the delay; replays and races return false. */
  @Transactional
  public boolean noticeOne(OverdueSplit split) {
    Instant now = clock.instant();
    if (!repo.markDelayNoticed(split.sellerOrderId(), now, cutoff(now))) {
      return false;
    }
    events.publishEvent(
        new ShippingDelayed(split.orderId(), split.sellerOrderId(), split.buyerId()));
    return true;
  }

  private static Instant cutoff(Instant now) {
    return now.minus(TrackingAnomaly.DISPATCH_DEADLINE);
  }
}
