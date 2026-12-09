package com.kovil.seller.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Daily sold-out rate sweep that writes SOLD_OUT_WARNING rows (S-31). */
@Component
class SellerPenaltyJob {

  private final SellerPenaltyService service;
  private final Clock clock;

  SellerPenaltyJob(SellerPenaltyService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @HeartbeatJob("seller-sold-out-sweep")
  @Scheduled(cron = "${kovil.seller.penalty.sweep-cron:0 40 3 * * *}")
  void sweep() {
    service.sweepSoldOut(clock.instant());
  }
}
