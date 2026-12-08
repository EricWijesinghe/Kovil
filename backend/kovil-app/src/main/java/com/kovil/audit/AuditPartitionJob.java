package com.kovil.audit;

import com.kovil.shared.scheduling.HeartbeatJob;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Keeps monthly audit_log partitions ahead of the clock. Idempotent; V45 seeds the first months.
 */
@Component
class AuditPartitionJob {

  static final int MONTHS_AHEAD = 3;

  private final AuditRepository repository;

  AuditPartitionJob(AuditRepository repository) {
    this.repository = repository;
  }

  @HeartbeatJob("audit-partition")
  @Scheduled(cron = "${kovil.audit.partition-cron:0 15 3 * * *}")
  void ensurePartitions() {
    repository.ensurePartitions(MONTHS_AHEAD);
  }
}
