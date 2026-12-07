package com.kovil.loyalty.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Nightly tier recompute from trailing 6-month paid spend. */
@Component
public class LoyaltyTierJob {

  private final LoyaltyQueryRepository queries;
  private final Clock clock;

  LoyaltyTierJob(LoyaltyQueryRepository queries, Clock clock) {
    this.queries = queries;
    this.clock = clock;
  }

  @HeartbeatJob(value = "loyalty-tier", maxLagMinutes = 1560)
  @Scheduled(cron = "${kovil.loyalty.tier-cron:0 30 3 * * *}", zone = "Asia/Seoul")
  @Transactional
  public int recomputeTiers() {
    Instant since =
        clock
            .instant()
            .atZone(ZoneOffset.UTC)
            .minusMonths(LoyaltyPolicy.TIER_WINDOW_MONTHS)
            .toInstant();
    queries.resetTiersWithoutSpendSince(since);
    List<LoyaltyQueryRepository.Spend> spends = queries.paidSpendSince(since);
    spends.forEach(s -> queries.setTier(s.buyerId(), Tier.forSpend(s.amountKrw()).name()));
    return spends.size();
  }
}
