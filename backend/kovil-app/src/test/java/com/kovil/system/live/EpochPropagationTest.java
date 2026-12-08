package com.kovil.system.live;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Two instances share one epoch store; each has its own hub and watcher, as in production. */
class EpochPropagationTest {

  private static final long POLL_MS = 50;

  private final InMemoryEpochStore sharedRow = new InMemoryEpochStore();
  private final ConfigStreamHub hubA = new ConfigStreamHub();
  private final ConfigStreamHub hubB = new ConfigStreamHub();
  private final ConfigEpoch writerOnA = new ConfigEpoch(sharedRow);
  private final EpochWatcher watcherA = new EpochWatcher(sharedRow, hubA);
  private final EpochWatcher watcherB = new EpochWatcher(sharedRow, hubB);
  private final ScheduledExecutorService loops = Executors.newScheduledThreadPool(2);

  @AfterEach
  void stopLoops() {
    loops.shutdownNow();
  }

  @Test
  void versionBumpOnOneInstanceReachesClientOnAnotherWithinTwoSeconds()
      throws InterruptedException {
    CountDownLatch arrived = new CountDownLatch(1);
    List<LiveEvent> seenOnB = new ArrayList<>();
    hubB.subscribe(
        LiveAudience.CUSTOMER,
        ConfigStreamHub.NO_REPLAY,
        event -> {
          if (event.key().equals("home.heroMessage")) {
            seenOnB.add(event);
            arrived.countDown();
          }
        });
    loops.scheduleAtFixedRate(watcherA::poll, 0, POLL_MS, TimeUnit.MILLISECONDS);
    loops.scheduleAtFixedRate(watcherB::poll, 0, POLL_MS, TimeUnit.MILLISECONDS);

    long version = writerOnA.bump("home.heroMessage");

    assertThat(arrived.await(2, TimeUnit.SECONDS)).isTrue();
    assertThat(seenOnB).containsExactly(new LiveEvent("home.heroMessage", version));
  }

  @Test
  void streamDropThenReconnectReplaysVersionsMissedWhilePolling() {
    List<LiveEvent> firstConnection = new ArrayList<>();
    Runnable drop =
        hubB.subscribe(LiveAudience.CUSTOMER, ConfigStreamHub.NO_REPLAY, firstConnection::add);
    watcherB.poll();
    writerOnA.bump("home.heroMessage");
    long lastSeen = sharedRow.read().version();
    drop.run();
    writerOnA.bump("payments.enabled");
    watcherB.poll();

    List<LiveEvent> reconnected = new ArrayList<>();
    hubB.subscribe(LiveAudience.CUSTOMER, lastSeen, reconnected::add);

    assertThat(reconnected).containsExactly(new LiveEvent("payments.enabled", 2));
    assertThat(firstConnection).isEmpty();
  }
}
