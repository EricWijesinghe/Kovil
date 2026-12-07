package com.kovil.settlement.api;

import java.util.UUID;

/**
 * Port to the payout provider (Toss 지급대행, contract and API unverified). Implementations live in
 * integration.tosspayout. payoutId is the idempotency key for the provider.
 */
public interface PayoutGateway {

  Submission submit(Command command);

  enum Outcome {
    SENT,
    FAILED
  }

  record Command(UUID payoutId, String bankCode, String accountNo, long amountKrw) {

    /** The account number is omitted so it never reaches logs or traces. */
    @Override
    public String toString() {
      return "PayoutGateway.Command[payoutId=" + payoutId + ", amountKrw=" + amountKrw + "]";
    }
  }

  record Submission(Outcome outcome, String providerKey) {}
}
