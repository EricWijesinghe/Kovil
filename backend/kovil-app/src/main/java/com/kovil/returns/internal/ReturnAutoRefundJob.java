package com.kovil.returns.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Refunds confirmed-arrival returns the seller left undecided for 3 business days (S-29). */
@Component
class ReturnAutoRefundJob {

  private final SellerReturnService service;
  private final Clock clock;

  ReturnAutoRefundJob(SellerReturnService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @HeartbeatJob("return-auto-refund")
  @Scheduled(fixedDelayString = "${kovil.returns.auto-refund-interval:PT1H}")
  void refundOverdue() {
    service.autoRefundOverdue(clock.instant());
  }
}
