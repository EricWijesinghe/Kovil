package com.kovil.shared.events;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** One consumer group on SQS: the event types it takes and the handler for each. */
public final class ExternalConsumer {

  private final String name;
  private final Map<String, Handler> handlers;

  private ExternalConsumer(String name, Map<String, Handler> handlers) {
    this.name = name;
    this.handlers = handlers;
  }

  public static Builder builder(String name) {
    return new Builder(name);
  }

  public String name() {
    return name;
  }

  boolean accepts(Class<?> type) {
    return handlers.containsKey(type.getName());
  }

  Optional<Handler> handler(String typeName) {
    return Optional.ofNullable(handlers.get(typeName));
  }

  record Handler(Class<?> type, Consumer<Object> fn) {}

  public static final class Builder {

    private final String name;
    private final Map<String, Handler> handlers = new LinkedHashMap<>();

    private Builder(String name) {
      this.name = name;
    }

    public <E> Builder on(Class<E> type, Consumer<E> handler) {
      handlers.put(type.getName(), new Handler(type, e -> handler.accept(type.cast(e))));
      return this;
    }

    public ExternalConsumer build() {
      return new ExternalConsumer(name, Map.copyOf(handlers));
    }
  }
}
