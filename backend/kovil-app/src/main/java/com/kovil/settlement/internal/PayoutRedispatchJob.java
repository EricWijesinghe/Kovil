package com.kovil.settlement.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Re-submits APPROVED payouts left behind by a crash or a gateway error after approval. The gateway
 * call is keyed by the payout id, so a re-dispatch cannot pay twice.
 */
@Component
class PayoutRedispatchJob {

  static final Duration STALE_AFTER = Duration.ofMinutes(5);

  /** Longer than the poll interval, so a claimed row is not picked by the next tick. */
  static final Duration LEASE = Duration.ofMinutes(10);

  static final int BATCH_SIZE = 50;

  private final PayoutRepository payouts;
  private final PayoutDispatcher dispatcher;
  private final Clock clock;

  PayoutRedispatchJob(PayoutRepository payouts, PayoutDispatcher dispatcher, Clock clock) {
    this.payouts = payouts;
    this.dispatcher = dispatcher;
    this.clock = clock;
  }

  @HeartbeatJob("settlement-payout-redispatch")
  @Scheduled(fixedDelayString = "${kovil.settlement.payout-redispatch-ms:300000}")
  void redispatchStale() {
    Instant now = clock.instant();
    List<PayoutRow> stale =
        payouts.claimStale(now, now.minus(STALE_AFTER), now.plus(LEASE), BATCH_SIZE);
    if (!stale.isEmpty()) {
      dispatcher.dispatchAll(stale);
    }
  }
}
