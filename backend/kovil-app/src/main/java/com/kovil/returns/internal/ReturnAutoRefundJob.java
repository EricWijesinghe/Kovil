package com.kovil.returns.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Refunds RETURNs the seller left unconfirmed for 3 business days after receipt (spec 2.x). */
@Component
class ReturnAutoRefundJob {

  private final SellerReturnService service;
  private final Clock clock;

  ReturnAutoRefundJob(SellerReturnService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @HeartbeatJob("returns-auto-refund")
  @Scheduled(fixedDelayString = "${kovil.returns.auto-refund.scan-interval:PT10M}")
  void refundUnconfirmed() {
    var now = clock.instant();
    for (UUID id : service.autoRefundCandidates(now)) {
      service.autoRefund(id, now);
    }
  }
}
