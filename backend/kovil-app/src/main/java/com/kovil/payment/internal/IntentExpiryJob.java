package com.kovil.payment.internal;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Marks unpaid payment intents EXPIRED once their 15-minute window passes. The order hold job
 * cancels the order on the same clock; confirm already rejects expired intents.
 */
@Component
class IntentExpiryJob {

  static final int BATCH_SIZE = 100;
  static final long SCAN_INTERVAL_MS = 60_000L;

  private final PaymentRepository repository;

  IntentExpiryJob(PaymentRepository repository) {
    this.repository = repository;
  }

  @Scheduled(fixedDelay = SCAN_INTERVAL_MS)
  void expireStaleIntents() {
    repository.expireStaleIntents(BATCH_SIZE);
  }
}
