package com.kovil.shared.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExternalConsumerTest {

  record Ping(long id) {}

  record Pong(long id) {}

  @Test
  void acceptsOnlyRegisteredTypes() {
    ExternalConsumer consumer = ExternalConsumer.builder("notify").on(Ping.class, p -> {}).build();

    assertThat(consumer.accepts(Ping.class)).isTrue();
    assertThat(consumer.accepts(Pong.class)).isFalse();
    assertThat(consumer.name()).isEqualTo("notify");
  }

  @Test
  void dispatchesToTypedHandlerByClassName() {
    List<Long> seen = new ArrayList<>();
    ExternalConsumer consumer =
        ExternalConsumer.builder("notify").on(Ping.class, p -> seen.add(p.id())).build();

    ExternalConsumer.Handler handler = consumer.handler(Ping.class.getName()).orElseThrow();
    handler.fn().accept(new Ping(7L));

    assertThat(handler.type()).isEqualTo(Ping.class);
    assertThat(seen).containsExactly(7L);
    assertThat(consumer.handler(Pong.class.getName())).isEmpty();
  }
}
