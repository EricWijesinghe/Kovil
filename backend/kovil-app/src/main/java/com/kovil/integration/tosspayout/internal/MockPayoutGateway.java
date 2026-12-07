package com.kovil.integration.tosspayout.internal;

import com.kovil.settlement.api.PayoutGateway;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default payout provider. Every submission is accepted as SENT. shortcut: no bank movement, swap
 * to the Toss 지급대행 adapter once the contract and API are verified (P4 owner gate).
 */
@Component
@ConditionalOnProperty(name = "kovil.payout.provider", havingValue = "mock", matchIfMissing = true)
class MockPayoutGateway implements PayoutGateway {

  @Override
  public Submission submit(Command command) {
    return new Submission(Outcome.SENT, "mock-" + command.payoutId());
  }
}
