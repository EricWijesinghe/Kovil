package com.kovil.catalog.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Nightly BEST badge ranking. Cron is overridable via kovil.catalog.best-seller-cron. */
@Component
class BestSellerRankJob {

  private static final Logger LOG = LoggerFactory.getLogger(BestSellerRankJob.class);

  private final BestSellerRanking ranking;

  BestSellerRankJob(BestSellerRanking ranking) {
    this.ranking = ranking;
  }

  @HeartbeatJob(value = "best-seller-rank", maxLagMinutes = 1560)
  @Scheduled(cron = "${kovil.catalog.best-seller-cron:0 45 3 * * *}")
  void run() {
    int ranked = ranking.rebuild(Instant.now());
    LOG.info("best-seller ranking rebuilt: {} products", ranked);
  }
}
