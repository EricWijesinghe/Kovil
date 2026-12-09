package com.kovil.order.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodic scan for paid orders that missed their dispatch deadline. */
@Component
class ShipDelayJob {

  private final ShipDelayService service;
  private final Clock clock;

  ShipDelayJob(ShipDelayService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @HeartbeatJob("ship-delay-notice")
  @Scheduled(fixedDelayString = "${kovil.order.ship-delay.scan-interval:PT5M}")
  void flagDelays() {
    service.flagDue(clock.instant());
  }
}
