package com.kovil.settlement.internal;

import com.kovil.settlement.api.PayoutGateway;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Moves SENT payouts to COMPLETED or FAILED from the provider's own status. A FAILED result
 * reverses the hold once, through the same idempotent journal key as a synchronous rejection.
 */
@Component
class PayoutStatusPollJob {

  static final int BATCH_SIZE = 100;

  /** Longer than a poll cycle's per-row work, shorter than the default poll interval. */
  static final Duration POLL_LEASE = Duration.ofMinutes(4);

  private final PayoutRepository payouts;
  private final PayoutGateway gateway;
  private final LedgerPoster poster;
  private final PayoutAudit audit;
  private final TransactionTemplate tx;
  private final Clock clock;

  PayoutStatusPollJob(
      PayoutRepository payouts,
      PayoutGateway gateway,
      LedgerPoster poster,
      PayoutAudit audit,
      TransactionTemplate tx,
      Clock clock) {
    this.payouts = payouts;
    this.gateway = gateway;
    this.poster = poster;
    this.audit = audit;
    this.tx = tx;
    this.clock = clock;
  }

  @HeartbeatJob("settlement-payout-poll")
  @Scheduled(fixedDelayString = "${kovil.settlement.payout-poll-ms:300000}")
  void pollSent() {
    Instant now = clock.instant();
    Instant lease = now.plus(POLL_LEASE);
    payouts.claimSentForPoll(now, lease, BATCH_SIZE).forEach(this::pollOne);
    payouts.claimUnknownForPoll(now, lease, BATCH_SIZE).forEach(this::resolveUnknown);
  }

  /**
   * An ambiguous dispatch is decided by the provider's status only. PENDING or an unreachable poll
   * leaves the row flagged, so it is never resubmitted on a guess.
   */
  private void resolveUnknown(PayoutRow row) {
    PayoutGateway.Status status;
    try {
      status = gateway.poll(row.id());
    } catch (RuntimeException ex) {
      String error = ex.getClass().getSimpleName();
      tx.executeWithoutResult(s -> payouts.setLastError(row.id(), error));
      return;
    }
    switch (status) {
      case COMPLETED ->
          tx.executeWithoutResult(
              s -> {
                payouts.setSubmitResult(row.id(), "SENT", row.id().toString(), null);
                payouts.clearUnknown(row.id());
              });
      case FAILED ->
          tx.executeWithoutResult(
              s -> {
                payouts.clearUnknown(row.id());
                fail(row);
              });
      case PENDING -> {
        // still unknown at the provider; next poll decides
      }
    }
  }

  private void pollOne(PayoutRow row) {
    PayoutGateway.Status status;
    try {
      status = gateway.poll(row.id());
    } catch (RuntimeException ex) {
      String error = ex.getClass().getSimpleName();
      tx.executeWithoutResult(s -> payouts.setLastError(row.id(), error));
      return;
    }
    switch (status) {
      case COMPLETED -> tx.executeWithoutResult(s -> complete(row.id()));
      case FAILED -> tx.executeWithoutResult(s -> fail(row));
      case PENDING -> {
        // still in flight at the provider; next poll decides
      }
    }
  }

  private void complete(UUID payoutId) {
    payouts.setStatus(payoutId, "COMPLETED");
    audit.record(null, null, "payout.completed", payoutId);
  }

  private void fail(PayoutRow row) {
    payouts.setStatus(row.id(), "FAILED");
    payouts.setLastError(row.id(), "provider failed");
    poster.postOnce(
        "payout_reversed",
        row.id(),
        LedgerJournals.payoutReversed(row.sellerId(), row.amountKrw()));
    audit.record(null, null, "payout.failed", row.id());
  }
}
