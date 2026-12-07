package com.kovil.integration.tosspayout.internal;

import com.kovil.settlement.api.PayoutGateway;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Toss 지급대행 adapter placeholder. Selected only when kovil.payout.provider=toss. Refuses every call
 * until the API is verified: JWE payload, batch endpoint and webhook names are unverified.
 */
@Component
@ConditionalOnProperty(name = "kovil.payout.provider", havingValue = "toss")
class TossPayoutGateway implements PayoutGateway {

  @Override
  public Submission submit(Command command) {
    throw new ProblemException(
        HttpStatus.NOT_IMPLEMENTED,
        ErrorCode.NOT_IMPLEMENTED,
        "Toss payout adapter not wired (contract unverified)");
  }
}
