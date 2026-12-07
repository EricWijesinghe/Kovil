package com.kovil.shared.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class ExternalEventConsumerTest {

  record Shipped(long orderId) {}

  private static final UUID MESSAGE = UUID.fromString("0190a000-0000-7000-8000-000000000099");
  private static final String BODY =
      "{\"id\":\""
          + MESSAGE
          + "\",\"type\":\""
          + Shipped.class.getName()
          + "\","
          + "\"payload\":{\"orderId\":42}}";

  private final ObjectMapper json = JsonMapper.builder().build();
  private final ProcessedMessageRepository processed = mock(ProcessedMessageRepository.class);
  private final PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
  private final SqsClient sqs = mock(SqsClient.class);
  private final List<Long> handled = new ArrayList<>();
  private final ExternalConsumer consumer =
      ExternalConsumer.builder("notify").on(Shipped.class, s -> handled.add(s.orderId())).build();
  private final ExternalEventConsumer under =
      new ExternalEventConsumer(
          List.of(consumer),
          new SqsEventsProperties(true, true, null, null, null),
          sqs,
          json,
          processed,
          txManager);

  @Test
  void firstDeliveryRunsHandler() {
    when(processed.markIfNew(anyString(), any())).thenReturn(true);

    under.consume(consumer, BODY);

    assertThat(handled).containsExactly(42L);
    verify(processed).markIfNew("notify", MESSAGE);
  }

  @Test
  void duplicateDeliverySkipsHandler() {
    when(processed.markIfNew(anyString(), any())).thenReturn(false);

    under.consume(consumer, BODY);

    assertThat(handled).isEmpty();
  }

  @Test
  void unknownTypeIsRejectedNotDeleted() {
    String body = BODY.replace(Shipped.class.getName(), "com.example.Unknown");

    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalStateException.class, () -> under.consume(consumer, body));
    verify(processed, never()).markIfNew(anyString(), any());
  }

  @Test
  void successfulReceiveDeletesMessage() {
    when(processed.markIfNew(anyString(), any())).thenReturn(true);
    when(sqs.receiveMessage(any(ReceiveMessageRequest.class)))
        .thenReturn(receiveOf(BODY, "rh-1"));

    under.receive(consumer, "https://q/notify");

    assertThat(handled).containsExactly(42L);
    verify(sqs)
        .deleteMessage(
            DeleteMessageRequest.builder()
                .queueUrl("https://q/notify")
                .receiptHandle("rh-1")
                .build());
  }

  @Test
  void failedHandlerLeavesMessageForRedrive() {
    ExternalConsumer failing =
        ExternalConsumer.builder("notify")
            .on(
                Shipped.class,
                s -> {
                  throw new IllegalStateException("db down");
                })
            .build();
    when(processed.markIfNew(anyString(), any())).thenReturn(true);
    when(sqs.receiveMessage(any(ReceiveMessageRequest.class)))
        .thenReturn(receiveOf(BODY, "rh-2"));

    under.receive(failing, "https://q/notify");

    verify(sqs, never()).deleteMessage(any(DeleteMessageRequest.class));
  }

  @Test
  void malformedBodyLeavesMessageForRedrive() {
    when(sqs.receiveMessage(any(ReceiveMessageRequest.class)))
        .thenReturn(receiveOf("not-json", "rh-3"));

    under.receive(consumer, "https://q/notify");

    verify(sqs, never()).deleteMessage(any(DeleteMessageRequest.class));
    verify(processed, never()).markIfNew(anyString(), any());
  }

  @Test
  void pollReceivesFromEachConsumersQueue() {
    SqsEventsProperties props =
        new SqsEventsProperties(
            true, true, null, null, Map.of("notify", "https://q/notify"));
    ExternalEventConsumer polling =
        new ExternalEventConsumer(List.of(consumer), props, sqs, json, processed, txManager);
    when(sqs.receiveMessage(any(ReceiveMessageRequest.class)))
        .thenReturn(ReceiveMessageResponse.builder().build());

    polling.poll();

    verify(sqs)
        .receiveMessage(
            ReceiveMessageRequest.builder()
                .queueUrl("https://q/notify")
                .maxNumberOfMessages(ExternalEventConsumer.MAX_MESSAGES)
                .waitTimeSeconds(ExternalEventConsumer.WAIT_SECONDS)
                .build());
  }

  private static ReceiveMessageResponse receiveOf(String body, String receiptHandle) {
    return ReceiveMessageResponse.builder()
        .messages(Message.builder().body(body).receiptHandle(receiptHandle).build())
        .build();
  }
}
