package com.kovil.promo.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Starts and reverts seller period discounts when their window opens or closes. */
@Component
class PeriodDiscountJob {

  private final PeriodDiscountService service;
  private final Clock clock;

  PeriodDiscountJob(PeriodDiscountService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @HeartbeatJob("period-discount-sweep")
  @Scheduled(fixedDelayString = "${kovil.promo.period-discount.sweep-interval:PT1M}")
  void run() {
    service.sweep(clock.instant());
  }
}
