package com.kovil.order.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodic scan for groups nearing or past their dispatch deadline (S-22). */
@Component
class ShipDeadlineJob {

  private final ShipDeadlineService service;
  private final Clock clock;

  ShipDeadlineJob(ShipDeadlineService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @HeartbeatJob("order-ship-deadline")
  @Scheduled(fixedDelayString = "${kovil.order.ship-deadline.scan-interval:PT10M}")
  void scan() {
    service.scan(clock.instant());
  }
}
