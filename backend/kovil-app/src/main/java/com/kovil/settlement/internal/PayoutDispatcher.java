package com.kovil.settlement.internal;

import com.kovil.settlement.api.PayoutGateway;
import com.kovil.settlement.api.SettlementDtos.PayoutView;
import java.util.ArrayList;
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

  List<PayoutView> dispatchAll(List<PayoutRow> rows) {
    List<PayoutView> views = new ArrayList<>();
    for (int from = 0; from < rows.size(); from += PayoutGateway.MAX_BATCH) {
      int to = Math.min(rows.size(), from + PayoutGateway.MAX_BATCH);
      views.addAll(dispatchChunk(rows.subList(from, to)));
    }
    return views;
  }

  private List<PayoutView> dispatchChunk(List<PayoutRow> chunk) {
    List<PayoutGateway.Command> commands = chunk.stream().map(this::command).toList();
    List<PayoutGateway.Submission> submissions;
    try {
      submissions = gateway.submitAll(commands);
      if (submissions.size() != chunk.size()) {
        throw new IllegalStateException("provider returned a partial batch");
      }
    } catch (RuntimeException ex) {
      String error = ex.getClass().getSimpleName();
      tx.executeWithoutResult(s -> chunk.forEach(r -> payouts.setLastError(r.id(), error)));
      return chunk.stream().map(r -> current(r.id())).toList();
    }
    return tx.execute(status -> finishAll(chunk, submissions));
  }

  private PayoutGateway.Command command(PayoutRow row) {
    PayoutAccountService.Target target = accounts.target(row.sellerId());
    return new PayoutGateway.Command(
        row.id(), target.bankCode(), target.accountNo(), row.amountKrw());
  }

  private List<PayoutView> finishAll(
      List<PayoutRow> chunk, List<PayoutGateway.Submission> submissions) {
    for (int i = 0; i < chunk.size(); i++) {
      finish(chunk.get(i), submissions.get(i));
    }
    return chunk.stream().map(r -> current(r.id())).toList();
  }

  private void finish(PayoutRow row, PayoutGateway.Submission submission) {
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
