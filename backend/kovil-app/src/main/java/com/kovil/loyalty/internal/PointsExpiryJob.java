package com.kovil.loyalty.internal;

import java.time.Clock;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Expires due points, one user per transaction. Users with expired lots are picked in batches. */
@Component
public class PointsExpiryJob {

  private final LoyaltyLedgerRepository repo;
  private final LoyaltyLedger ledger;
  private final Clock clock;

  PointsExpiryJob(LoyaltyLedgerRepository repo, LoyaltyLedger ledger, Clock clock) {
    this.repo = repo;
    this.ledger = ledger;
    this.clock = clock;
  }

  @Scheduled(fixedDelayString = "${kovil.loyalty.expiry-interval:PT1H}")
  public int expireDue() {
    List<Long> users = repo.usersWithExpiredLots(clock.instant(), LoyaltyPolicy.EXPIRY_BATCH);
    users.forEach(ledger::expireDue);
    return users.size();
  }
}
