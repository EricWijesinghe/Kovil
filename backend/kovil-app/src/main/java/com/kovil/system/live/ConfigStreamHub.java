package com.kovil.system.live;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

/**
 * In-process fan-out of epoch changes to SSE subscribers of one instance. Each subscriber only
 * receives keys its audience allows. A subscriber that throws is dropped, the others still get the
 * event.
 */
@Component
public class ConfigStreamHub {

  /** Passed as lastSeen when the client sent no Last-Event-ID: nothing to replay. */
  public static final long NO_REPLAY = Long.MAX_VALUE;

  private final List<Subscriber> subscribers = new CopyOnWriteArrayList<>();
  private final List<Runnable> changeListeners = new CopyOnWriteArrayList<>();
  private volatile Epoch latest = Epoch.ZERO;

  /**
   * Registers a sink. If the client's lastSeen is behind the latest epoch this instance knows, the
   * newer event is replayed at once (Last-Event-ID catch-up after a reconnect).
   *
   * @return unsubscribe action, safe to call more than once
   */
  public Runnable subscribe(LiveAudience audience, long lastSeen, Consumer<LiveEvent> sink) {
    Subscriber subscriber = new Subscriber(audience, sink);
    subscribers.add(subscriber);
    if (latest.version() > lastSeen) {
      deliver(subscriber, latest);
    }
    return () -> subscribers.remove(subscriber);
  }

  /** In-process hook for caches that must drop on any epoch change, not only on SSE clients. */
  public void onChange(Runnable listener) {
    changeListeners.add(listener);
  }

  public void publish(Epoch epoch) {
    latest = epoch;
    changeListeners.forEach(Runnable::run);
    for (Subscriber subscriber : subscribers) {
      deliver(subscriber, epoch);
    }
  }

  public int subscriberCount() {
    return subscribers.size();
  }

  private void deliver(Subscriber subscriber, Epoch epoch) {
    if (epoch.key() == null || !subscriber.audience().allows(epoch.key())) {
      return;
    }
    try {
      subscriber.sink().accept(new LiveEvent(epoch.key(), epoch.version()));
    } catch (RuntimeException dead) {
      subscribers.remove(subscriber);
    }
  }

  private record Subscriber(LiveAudience audience, Consumer<LiveEvent> sink) {}
}
