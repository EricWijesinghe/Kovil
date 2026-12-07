package com.kovil.shared.events;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import tools.jackson.databind.ObjectMapper;

/**
 * Worker-side consumer. Dedupe row and handler share one transaction, so a retried message runs its
 * handler once. A failed message is not deleted; SQS redrives it and the DLQ takes it after
 * maxReceiveCount.
 */
@Component
@ConditionalOnProperty(
    name = {"kovil.events.sqs.enabled", "kovil.events.sqs.worker-enabled"},
    havingValue = "true")
class ExternalEventConsumer {

  private static final Logger LOG = LoggerFactory.getLogger(ExternalEventConsumer.class);
  static final int MAX_MESSAGES = 10;
  static final int WAIT_SECONDS = 10;

  private final List<ExternalConsumer> consumers;
  private final SqsEventsProperties props;
  private final SqsClient sqs;
  private final ObjectMapper json;
  private final ProcessedMessageRepository processed;
  private final TransactionTemplate tx;

  ExternalEventConsumer(
      List<ExternalConsumer> consumers,
      SqsEventsProperties props,
      SqsClient sqs,
      ObjectMapper json,
      ProcessedMessageRepository processed,
      PlatformTransactionManager txManager) {
    this.consumers = consumers;
    this.props = props;
    this.sqs = sqs;
    this.json = json;
    this.processed = processed;
    this.tx = new TransactionTemplate(txManager);
  }

  @HeartbeatJob("events-sqs-consume")
  @Scheduled(fixedDelayString = "${kovil.events.sqs.consume-poll-ms:1000}")
  void poll() {
    for (ExternalConsumer consumer : consumers) {
      String queueUrl = props.queues().get(consumer.name());
      receive(consumer, queueUrl);
    }
  }

  void receive(ExternalConsumer consumer, String queueUrl) {
    List<Message> messages =
        sqs.receiveMessage(
                ReceiveMessageRequest.builder()
                    .queueUrl(queueUrl)
                    .maxNumberOfMessages(MAX_MESSAGES)
                    .waitTimeSeconds(WAIT_SECONDS)
                    .build())
            .messages();
    for (Message message : messages) {
      handleOne(consumer, queueUrl, message);
    }
  }

  private void handleOne(ExternalConsumer consumer, String queueUrl, Message message) {
    try {
      consume(consumer, message.body());
    } catch (RuntimeException e) {
      LOG.warn("event handling failed for consumer {}; left for SQS redrive", consumer.name(), e);
      return;
    }
    sqs.deleteMessage(
        DeleteMessageRequest.builder()
            .queueUrl(queueUrl)
            .receiptHandle(message.receiptHandle())
            .build());
  }

  void consume(ExternalConsumer consumer, String body) {
    EventEnvelope envelope = json.readValue(body, EventEnvelope.class);
    ExternalConsumer.Handler handler =
        consumer
            .handler(envelope.type())
            .orElseThrow(() -> new IllegalStateException("no handler for " + envelope.type()));
    tx.executeWithoutResult(status -> dispatch(consumer.name(), envelope, handler));
  }

  private void dispatch(String consumer, EventEnvelope envelope, ExternalConsumer.Handler handler) {
    if (!processed.markIfNew(consumer, envelope.id())) {
      return;
    }
    handler.fn().accept(json.treeToValue(envelope.payload(), handler.type()));
  }
}
