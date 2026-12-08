package com.kovil.privacy.internal;

import com.kovil.privacy.internal.ExportRepository.ExportRow;
import com.kovil.shared.scheduling.HeartbeatJob;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Async worker: builds pending exports, then expires old files. Failures are recorded, not retried
 * silently.
 */
@Component
class ExportProcessor {

  private static final Logger LOG = LoggerFactory.getLogger(ExportProcessor.class);
  static final Duration FILE_TTL = Duration.ofDays(7);
  static final int BATCH = 20;

  /** A crashed worker's claim lapses after this, so the export is retried by another worker. */
  static final Duration CLAIM_LEASE = Duration.ofMinutes(10);

  static final String FAILURE_CODE = "EXPORT_BUILD_FAILED";

  private final ExportRepository exports;
  private final ExportBuilder builder;
  private final UserAccounts accounts;
  private final ObjectProvider<ExportStorage> storage;
  private final Clock clock;

  ExportProcessor(
      ExportRepository exports,
      ExportBuilder builder,
      UserAccounts accounts,
      ObjectProvider<ExportStorage> storage,
      Clock clock) {
    this.exports = exports;
    this.builder = builder;
    this.accounts = accounts;
    this.storage = storage;
    this.clock = clock;
  }

  @HeartbeatJob("privacy-export")
  @Scheduled(fixedDelayString = "${kovil.privacy.export.poll-interval:PT1M}")
  void run() {
    ExportStorage store = storage.getIfAvailable();
    if (store == null) {
      return;
    }
    Instant now = clock.instant();
    for (ExportRow row : exports.claimPending(now, now.plus(CLAIM_LEASE), BATCH)) {
      process(row, store);
    }
    exports.expireDue(now);
  }

  private void process(ExportRow row, ExportStorage store) {
    try {
      Instant now = clock.instant();
      UUID publicId = accounts.findById(row.userId()).map(UserAccount::publicId).orElseThrow();
      String key = publicId + "/" + row.id() + ".json";
      store.put(key, builder.build(row.userId(), now));
      exports.markReady(row.id(), key, now.plus(FILE_TTL), now);
    } catch (RuntimeException e) {
      LOG.warn("privacy.export failed id={} cause={}", row.id(), e.getClass().getSimpleName());
      exports.markFailed(row.id(), FAILURE_CODE, clock.instant());
    }
  }
}
