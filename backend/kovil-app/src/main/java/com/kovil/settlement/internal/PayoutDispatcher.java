package com.kovil.settlement.internal;

import com.kovil.settlement.api.PayoutGateway;
import com.kovil.settlement.api.SettlementDtos.PayoutView;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Submits an approved payout outside any open transaction. A gateway exception is ambiguous, so the
 * row stays APPROVED for a status poll; it is never resubmitted under a new key.
 */
@Component
class PayoutDispatcher {

  private final PayoutGateway gateway;
  private final PayoutAccountService accounts;
  private final PayoutRepository payouts;
  private final LedgerPoster poster;
  private final PayoutAudit audit;
  private final TransactionTemplate tx;

  PayoutDispatcher(
      PayoutGateway gateway,
      PayoutAccountService accounts,
      PayoutRepository payouts,
      LedgerPoster poster,
      PayoutAudit audit,
      TransactionTemplate tx) {
    this.gateway = gateway;
    this.accounts = accounts;
    this.payouts = payouts;
    this.poster = poster;
    this.audit = audit;
    this.tx = tx;
  }

  PayoutView dispatch(PayoutRow row) {
    PayoutAccountService.Target target = accounts.target(row.sellerId());
    PayoutGateway.Submission submission;
    try {
      submission =
          gateway.submit(
              new PayoutGateway.Command(
                  row.id(), target.bankCode(), target.accountNo(), row.amountKrw()));
    } catch (RuntimeException ex) {
      tx.executeWithoutResult(s -> payouts.setLastError(row.id(), ex.getClass().getSimpleName()));
      return current(row.id());
    }
    return tx.execute(status -> finish(row, submission));
  }

  private PayoutView finish(PayoutRow row, PayoutGateway.Submission submission) {
    if (submission.outcome() == PayoutGateway.Outcome.SENT) {
      payouts.setSubmitResult(row.id(), "SENT", submission.providerKey(), null);
    } else {
      payouts.setSubmitResult(row.id(), "FAILED", submission.providerKey(), "provider rejected");
      poster.postOnce(
          "payout_reversed",
          row.id(),
          LedgerJournals.payoutReversed(row.sellerId(), row.amountKrw()));
    }
    audit.record(null, null, "payout.dispatched", row.id());
    return current(row.id());
  }

  private PayoutView current(UUID payoutId) {
    return PayoutViews.of(payouts.find(payoutId).orElseThrow());
  }
}
