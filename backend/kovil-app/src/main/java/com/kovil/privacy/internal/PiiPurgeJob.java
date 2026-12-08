package com.kovil.privacy.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Clears PII of deleted accounts once their retention window has passed. Idempotent. */
@Component
class PiiPurgeJob {

  private static final Logger LOG = LoggerFactory.getLogger(PiiPurgeJob.class);
  static final int BATCH = 500;
  static final int MAX_BATCHES = 100;

  private final SubjectRepository subjects;
  private final Clock clock;

  PiiPurgeJob(SubjectRepository subjects, Clock clock) {
    this.subjects = subjects;
    this.clock = clock;
  }

  @HeartbeatJob(value = "privacy-pii-purge", maxLagMinutes = 1560)
  @Scheduled(cron = "${kovil.privacy.purge-cron:0 40 3 * * *}", zone = "Asia/Seoul")
  void run() {
    int total = 0;
    for (int i = 0; i < MAX_BATCHES; i++) {
      int n = subjects.anonymizeDue(clock.instant(), BATCH);
      total += n;
      if (n < BATCH) {
        break;
      }
    }
    LOG.info("privacy.pii_purge anonymized={}", total);
  }
}
