package com.kovil.payment.internal;

import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Marks unpaid payment intents EXPIRED once their 15-minute window passes, and fails virtual
 * accounts whose deposit window closed. The order hold job cancels the order on the same clock;
 * confirm already rejects expired intents.
 */
@Component
class IntentExpiryJob {

  private static final Logger LOG = LoggerFactory.getLogger(IntentExpiryJob.class);

  static final int BATCH_SIZE = 100;
  static final long SCAN_INTERVAL_MS = 60_000L;

  private final PaymentRepository repository;
  private final PaymentTransitions transitions;

  IntentExpiryJob(PaymentRepository repository, PaymentTransitions transitions) {
    this.repository = repository;
    this.transitions = transitions;
  }

  @HeartbeatJob("payment-intent-expiry")
  @Scheduled(fixedDelay = SCAN_INTERVAL_MS)
  void expireStaleIntents() {
    repository.expireStaleIntents(BATCH_SIZE);
    expireVirtualAccounts();
  }

  private void expireVirtualAccounts() {
    List<Intent> lapsed = repository.findExpiredVirtualAccounts(BATCH_SIZE);
    lapsed.forEach(this::expireIsolated);
  }

  /** One lapsed account must not block the others; the next sweep retries it. */
  private void expireIsolated(Intent intent) {
    try {
      transitions.expireVirtualAccount(intent);
    } catch (RuntimeException ex) {
      LOG.error("virtual account expiry failed for intent {}", intent.id(), ex);
    }
  }
}
