package com.kovil.shared.events;

import com.kovil.shared.id.Ids;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Writes one outbox row per matching consumer inside the publisher's transaction. Fails closed: a
 * missing queue URL stops startup, and a serialization error rolls back the publishing tx.
 */
@Component
@ConditionalOnProperty(name = "kovil.events.sqs.enabled", havingValue = "true")
class EventExternalizer {

  private final List<ExternalConsumer> consumers;
  private final SqsEventsProperties props;
  private final EventOutboxRepository outbox;
  private final ObjectMapper json;

  EventExternalizer(
      List<ExternalConsumer> consumers,
      SqsEventsProperties props,
      EventOutboxRepository outbox,
      ObjectMapper json) {
    for (ExternalConsumer consumer : consumers) {
      if (!props.queues().containsKey(consumer.name())) {
        throw new IllegalStateException(
            "kovil.events.sqs.queues." + consumer.name() + " is required when SQS events are on");
      }
    }
    this.consumers = consumers;
    this.props = props;
    this.outbox = outbox;
    this.json = json;
  }

  @EventListener
  void externalize(Object event) {
    for (ExternalConsumer consumer : consumers) {
      if (consumer.accepts(event.getClass())) {
        UUID id = Ids.newUuidV7();
        String envelope =
            json.writeValueAsString(
                new EventEnvelope(id, event.getClass().getName(), json.valueToTree(event)));
        outbox.insert(
            id,
            consumer.name(),
            props.queues().get(consumer.name()),
            event.getClass().getName(),
            envelope);
      }
    }
  }
}
