package com.kovil.shared.events;

import com.kovil.shared.events.EventOutboxRepository.OutboxRow;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

/** Worker-side relay: sends due outbox rows to SQS. Six failed attempts park the row as DLQ. */
@Component
@ConditionalOnProperty(
    name = {"kovil.events.sqs.enabled", "kovil.events.sqs.worker-enabled"},
    havingValue = "true")
class OutboxRelay {

  static final int BATCH_SIZE = 20;
  static final int MAX_ATTEMPTS = 6;
  static final Duration LEASE = Duration.ofMinutes(5);
  static final int BACKOFF_BASE_MINUTES = 1;

  private final EventOutboxRepository outbox;
  private final SqsClient sqs;
  private final Clock clock;

  OutboxRelay(EventOutboxRepository outbox, SqsClient sqs, Clock clock) {
    this.outbox = outbox;
    this.sqs = sqs;
    this.clock = clock;
  }

  @HeartbeatJob("events-outbox-relay")
  @Scheduled(fixedDelayString = "${kovil.events.sqs.relay-poll-ms:5000}")
  void relay() {
    Instant now = clock.instant();
    List<OutboxRow> due = outbox.claimDue(now, now.plus(LEASE), BATCH_SIZE);
    due.forEach(this::send);
  }

  void send(OutboxRow row) {
    try {
      sqs.sendMessage(
          SendMessageRequest.builder()
              .queueUrl(row.queueUrl())
              .messageBody(row.envelope())
              .build());
      outbox.markSent(row.id(), clock.instant());
    } catch (SdkException e) {
      recordFailure(row, e.getMessage());
    }
  }

  void recordFailure(OutboxRow row, String error) {
    int attempts = row.attempts() + 1;
    if (attempts >= MAX_ATTEMPTS) {
      outbox.markDead(row.id(), attempts, error);
      return;
    }
    Duration backoff = Duration.ofMinutes((long) BACKOFF_BASE_MINUTES << attempts);
    outbox.markRetry(row.id(), attempts, clock.instant().plus(backoff), error);
  }
}
