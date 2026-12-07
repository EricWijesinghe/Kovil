package com.kovil.auth.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Purges consumed step-up grants once they expire, keeping the single-use table small. */
@Component
class StepUpPurgeJob {

  private final StepUpGrantRepository grants;
  private final Clock clock;

  StepUpPurgeJob(StepUpGrantRepository grants, Clock clock) {
    this.grants = grants;
    this.clock = clock;
  }

  @HeartbeatJob("step-up-purge")
  @Scheduled(cron = "${kovil.auth.step-up-purge-cron:0 30 * * * *}")
  void purge() {
    grants.purgeConsumed(clock.instant());
  }
}
