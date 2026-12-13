package com.kovil.settlement.internal;

import com.kovil.shared.config.NonProdAdapters;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * The 24 h hold on a new or changed payout account (ADR-041). The stg-only switch {@code
 * kovil.payout.account-hold.skip-for-testing} (test guide setup item 6) removes the wait so testers
 * can pay out right after registering an account; startup fails if it is on under the prod profile.
 */
@Component
class PayoutAccountHold {

  private final Duration hold;

  PayoutAccountHold(
      @Value("${kovil.payout.account-hold.skip-for-testing:false}") boolean skipForTesting,
      Environment environment) {
    if (skipForTesting) {
      NonProdAdapters.requireTestProfile(environment, "payout account hold skip");
    }
    this.hold = skipForTesting ? Duration.ZERO : PayoutPolicy.NEW_ACCOUNT_HOLD;
  }

  boolean elapsed(Instant accountSetAt, Instant now) {
    return !now.isBefore(until(accountSetAt));
  }

  Instant until(Instant accountSetAt) {
    return accountSetAt.plus(hold);
  }
}
