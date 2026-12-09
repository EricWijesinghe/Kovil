package com.kovil.seller.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs the sold-out rate sweep once a day, KST. */
@Component
class SellerPenaltyJob {

  private final SellerPenaltyService service;
  private final Clock clock;

  SellerPenaltyJob(SellerPenaltyService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @HeartbeatJob("seller-penalty-sweep")
  @Scheduled(cron = "${kovil.seller.penalty.cron:0 10 0 * * *}", zone = "Asia/Seoul")
  void sweep() {
    service.evaluate(clock.instant());
  }
}
