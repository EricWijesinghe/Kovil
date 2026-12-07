package com.kovil.loyalty.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Expires due points, one user per transaction. Users with expired lots are picked in batches. */
@Component
public class PointsExpiryJob {

  private static final Logger LOG = LoggerFactory.getLogger(PointsExpiryJob.class);

  private final LoyaltyLedgerRepository repo;
  private final LoyaltyLedger ledger;
  private final Clock clock;

  PointsExpiryJob(LoyaltyLedgerRepository repo, LoyaltyLedger ledger, Clock clock) {
    this.repo = repo;
    this.ledger = ledger;
    this.clock = clock;
  }

  /** One user's failure must not block the users behind it; the next sweep picks them up again. */
  private void expireIsolated(long userId) {
    try {
      ledger.expireDue(userId);
    } catch (RuntimeException ex) {
      LOG.error("points expiry failed for user {}", userId, ex);
    }
  }

  @HeartbeatJob("points-expiry")
  @Scheduled(fixedDelayString = "${kovil.loyalty.expiry-interval:PT1H}")
  public int expireDue() {
    List<Long> users = repo.usersWithExpiredLots(clock.instant(), LoyaltyPolicy.EXPIRY_BATCH);
    users.forEach(this::expireIsolated);
    return users.size();
  }
}
