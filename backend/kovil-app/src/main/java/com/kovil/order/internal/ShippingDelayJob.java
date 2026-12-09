package com.kovil.order.internal;

import com.kovil.order.internal.OrderRows.OverdueSplit;
import com.kovil.shared.scheduling.HeartbeatJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scans for paid splits past the dispatch deadline. Each split is its own tx; a failure retries
 * next tick.
 */
@Component
class ShippingDelayJob {

  static final long SCAN_INTERVAL_MS = 300_000L;

  private static final Logger LOG = LoggerFactory.getLogger(ShippingDelayJob.class);

  private final ShippingDelayService delays;

  ShippingDelayJob(ShippingDelayService delays) {
    this.delays = delays;
  }

  @HeartbeatJob("shipping-delay-notice")
  @Scheduled(fixedDelay = SCAN_INTERVAL_MS)
  void noticeDelays() {
    for (OverdueSplit split : delays.overdue()) {
      noticeOne(split);
    }
  }

  private void noticeOne(OverdueSplit split) {
    try {
      delays.noticeOne(split);
    } catch (RuntimeException ex) {
      LOG.error("shipping delay notice failed sellerOrderId={}", split.sellerOrderId(), ex);
    }
  }
}
