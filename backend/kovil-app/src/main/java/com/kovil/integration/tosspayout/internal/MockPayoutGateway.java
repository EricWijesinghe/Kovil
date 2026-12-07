package com.kovil.integration.tosspayout.internal;

import com.kovil.settlement.api.PayoutGateway;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * Local payout provider. Every submission is accepted and completes on the next poll. Refuses to
 * start under the prod profile so a missing kovil.payout.provider can never move money silently.
 */
@Component
@ConditionalOnProperty(name = "kovil.payout.provider", havingValue = "mock", matchIfMissing = true)
class MockPayoutGateway implements PayoutGateway {

  MockPayoutGateway(Environment environment) {
    if (environment.acceptsProfiles(Profiles.of("prod"))) {
      throw new IllegalStateException("mock payout provider is not allowed in prod");
    }
  }

  @Override
  public Submission submit(Command command) {
    return new Submission(Outcome.SENT, "mock-" + command.payoutId());
  }

  @Override
  public Status poll(UUID payoutId) {
    return Status.COMPLETED;
  }
}
