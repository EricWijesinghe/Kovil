package com.kovil.returns.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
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

  /** Upper bound per tick (MAX_PAGES x BATCH rows); a larger backlog continues next tick. */
  static final int MAX_PAGES = 20;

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
    ReturnRepository.Arrival after = null;
    for (int page = 0; page < MAX_PAGES; page++) {
      List<ReturnRepository.Arrival> due = service.duePage(now, after);
      for (ReturnRepository.Arrival a : due) {
        refunded += refundOne(a.id(), now) ? 1 : 0;
      }
      if (due.size() < ReturnAutoRefundService.BATCH) {
        break;
      }
      after = due.get(due.size() - 1);
    }
    if (refunded > 0) {
      LOG.info("auto-refunded {} returns", refunded);
    }
    return refunded;
  }

  private boolean refundOne(UUID id, Instant now) {
    try {
      return service.refundIfDue(id, now);
    } catch (RuntimeException ex) {
      LOG.error("return auto refund failed returnId={}", id, ex);
      return false;
    }
  }
}
