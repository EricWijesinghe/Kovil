package com.kovil.returns.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runs the BR-30 auto refund. Each row commits on its own; a row that fails (PG down, settlement
 * error) is logged and retried on the next tick, so one bad row cannot block the batch behind it.
 */
@Component
class ReturnAutoRefundJob {

  private static final Logger LOG = LoggerFactory.getLogger(ReturnAutoRefundJob.class);

  private final ReturnAutoRefundService service;
  private final Clock clock;

  ReturnAutoRefundJob(ReturnAutoRefundService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @HeartbeatJob("returns-auto-refund")
  @Scheduled(fixedDelayString = "${kovil.returns.auto-refund.scan-interval:PT10M}")
  public int refundDue() {
    Instant now = clock.instant();
    int refunded = 0;
    for (UUID id : service.dueIds(now)) {
      try {
        if (service.refundIfDue(id, now)) {
          refunded++;
        }
      } catch (RuntimeException ex) {
        LOG.error("return auto refund failed returnId={}", id, ex);
      }
    }
    if (refunded > 0) {
      LOG.info("auto-refunded {} returns", refunded);
    }
    return refunded;
  }
}
