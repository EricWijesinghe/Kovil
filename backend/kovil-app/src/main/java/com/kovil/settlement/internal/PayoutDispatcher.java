package com.kovil.settlement.internal;

import com.kovil.settlement.api.PayoutGateway;
import com.kovil.settlement.api.SettlementDtos.PayoutView;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Submits approved payouts outside any open transaction, at most 100 per provider call. A gateway
 * exception is ambiguous, so the row stays APPROVED for a status poll; it is never resubmitted
 * under a new key.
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
    return dispatchAll(List.of(row)).get(0);
  }

  /**
   * One provider request per payout, so each outcome stands alone. A thrown call is ambiguous: the
   * provider may have accepted it, so the row is flagged and never resubmitted until polled.
   */
  List<PayoutView> dispatchAll(List<PayoutRow> rows) {
    return rows.stream().map(this::dispatchOne).toList();
  }

  private PayoutView dispatchOne(PayoutRow row) {
    PayoutGateway.Submission submission;
    try {
      submission = gateway.submit(command(row));
    } catch (RuntimeException ex) {
      String error = ex.getClass().getSimpleName();
      tx.executeWithoutResult(s -> payouts.markUnknown(row.id(), error));
      return current(row.id());
    }
    tx.executeWithoutResult(s -> finish(row, submission));
    return current(row.id());
  }

  private PayoutGateway.Command command(PayoutRow row) {
    PayoutAccountService.Target target = accounts.target(row.sellerId());
    return new PayoutGateway.Command(
        row.id(), target.bankCode(), target.accountNo(), row.amountKrw());
  }

  private void finish(PayoutRow row, PayoutGateway.Submission submission) {
    payouts.clearUnknown(row.id());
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
  }

  private PayoutView current(UUID payoutId) {
    return PayoutViews.of(payouts.find(payoutId).orElseThrow());
  }
}
