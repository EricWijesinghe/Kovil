package com.kovil.shared.events;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.events.EventOutboxRepository.OutboxRow;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

class OutboxRelayTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
  private final EventOutboxRepository outbox = mock(EventOutboxRepository.class);
  private final SqsClient sqs = mock(SqsClient.class);
  private final OutboxRelay relay = new OutboxRelay(outbox, sqs, clock);
  private final UUID id = UUID.fromString("0190a000-0000-7000-8000-000000000042");

  @Test
  void sendsEnvelopeAndMarksSent() {
    OutboxRow row = new OutboxRow(id, "https://q/notify", "{\"id\":\"x\"}", 0);

    relay.send(row);

    verify(sqs).sendMessage(any(SendMessageRequest.class));
    verify(outbox).markSent(id, NOW);
  }

  @Test
  void sqsFailureSchedulesBackoffRetry() {
    when(sqs.sendMessage(any(SendMessageRequest.class)))
        .thenThrow(SdkClientException.create("boom"));
    OutboxRow row = new OutboxRow(id, "https://q/notify", "{}", 2);

    relay.send(row);

    verify(outbox).markRetry(id, 3, NOW.plusSeconds(8 * 60), "boom");
  }

  @Test
  void sixthFailureParksRowAsDead() {
    when(sqs.sendMessage(any(SendMessageRequest.class)))
        .thenThrow(SdkClientException.create("boom"));

    relay.send(new OutboxRow(id, "https://q/notify", "{}", OutboxRelay.MAX_ATTEMPTS - 1));

    verify(outbox).markDead(id, OutboxRelay.MAX_ATTEMPTS, "boom");
  }
}
