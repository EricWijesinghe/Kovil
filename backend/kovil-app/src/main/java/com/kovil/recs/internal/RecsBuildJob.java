package com.kovil.recs.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Nightly related-products batch. Cron is overridable via kovil.recs.cron. */
@Component
class RecsBuildJob {

  private static final Logger LOG = LoggerFactory.getLogger(RecsBuildJob.class);

  private final RecsService service;

  RecsBuildJob(RecsService service) {
    this.service = service;
  }

  @HeartbeatJob(value = "recs-build", maxLagMinutes = 1560)
  @Scheduled(cron = "${kovil.recs.cron:0 30 3 * * *}")
  void run() {
    int products = service.rebuild();
    LOG.info("related products rebuilt for {} live products", products);
  }
}
