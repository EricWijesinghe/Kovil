package com.kovil.settlement.api;

import java.util.List;
import java.util.UUID;

/**
 * Port to the payout provider (Toss 지급대행). Implementations live in integration.tosspayout. payoutId
 * is the idempotency key for the provider; a batch is at most 100 commands.
 */
public interface PayoutGateway {

  int MAX_BATCH = 100;

  Submission submit(Command command);

  /** Default falls back to one request per command; the Toss adapter sends one batch request. */
  default List<Submission> submitAll(List<Command> commands) {
    return commands.stream().map(this::submit).toList();
  }

  /** Provider-side status of a previously submitted payout. */
  Status poll(UUID payoutId);

  enum Outcome {
    SENT,
    FAILED
  }

  enum Status {
    PENDING,
    COMPLETED,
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
