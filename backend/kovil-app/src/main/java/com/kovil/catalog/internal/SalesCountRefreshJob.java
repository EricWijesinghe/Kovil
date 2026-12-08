package com.kovil.catalog.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Minute-level sales counter refresh feeding the POPULAR sort. Off unless the flag is on. */
@Component
@ConditionalOnProperty(name = "kovil.scale.sales-count.enabled", havingValue = "true")
class SalesCountRefreshJob {

  private static final Logger LOG = LoggerFactory.getLogger(SalesCountRefreshJob.class);

  private final SalesCountRefresh refresh;

  SalesCountRefreshJob(SalesCountRefresh refresh) {
    this.refresh = refresh;
  }

  @HeartbeatJob(value = "sales-count-refresh", maxLagMinutes = 10)
  @Scheduled(fixedDelayString = "${kovil.catalog.sales-count-refresh-ms:60000}")
  void run() {
    int written = refresh.refresh(Instant.now());
    LOG.debug("sales counts refreshed: {} products", written);
  }
}
