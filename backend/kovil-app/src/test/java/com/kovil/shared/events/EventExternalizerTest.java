package com.kovil.shared.events;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class EventExternalizerTest {

  record Shipped(long orderId) {}

  private final ObjectMapper json = JsonMapper.builder().build();
  private final EventOutboxRepository outbox = mock(EventOutboxRepository.class);
  private final ExternalConsumer consumer =
      ExternalConsumer.builder("notify").on(Shipped.class, s -> {}).build();

  @Test
  void writesOneRowPerMatchingConsumer() {
    SqsEventsProperties props =
        new SqsEventsProperties(true, false, null, null, Map.of("notify", "https://q/notify"));
    EventExternalizer under = new EventExternalizer(List.of(consumer), props, outbox, json);

    under.externalize(new Shipped(42L));
    under.externalize("not routed");

    verify(outbox).insert(any(), anyString(), anyString(), anyString(), anyString());
    verifyNoMoreInteractions(outbox);
  }

  @Test
  void missingQueueUrlFailsStartup() {
    SqsEventsProperties props = new SqsEventsProperties(true, false, null, null, Map.of());

    assertThatThrownBy(() -> new EventExternalizer(List.of(consumer), props, outbox, json))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("kovil.events.sqs.queues.notify");
  }
}
