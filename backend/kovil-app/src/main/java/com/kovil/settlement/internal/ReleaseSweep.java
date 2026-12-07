package com.kovil.settlement.internal;

import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Releases payables whose D+N hold has elapsed (ADR-032 release rule, saga R1). */
@Component
class ReleaseSweep {

  private final SettlementService settlement;
  private final Clock clock;

  ReleaseSweep(SettlementService settlement, Clock clock) {
    this.settlement = settlement;
    this.clock = clock;
  }

  @Scheduled(fixedDelayString = "${kovil.settlement.release-poll-ms:3600000}")
  void run() {
    settlement.releaseDue(clock.instant());
  }
}
