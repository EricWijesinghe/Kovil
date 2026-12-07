package com.kovil.shared.idempotency;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Daily purge of idempotency rows past their 15-day retention. */
@Component
class IdempotencyCleanupJob {

  static final String DAILY_AT_0330 = "0 30 3 * * *";

  private final IdempotencyRepository repository;

  IdempotencyCleanupJob(IdempotencyRepository repository) {
    this.repository = repository;
  }

  @Scheduled(cron = DAILY_AT_0330)
  void purgeExpired() {
    repository.deleteExpired();
  }
}
