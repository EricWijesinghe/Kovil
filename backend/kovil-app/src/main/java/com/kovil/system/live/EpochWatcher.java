package com.kovil.system.live;

import com.kovil.shared.scheduling.HeartbeatJob;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Polls the shared epoch and feeds changes into this instance's hub. This is how a bump made on
 * another instance reaches local SSE clients; the poll interval bounds the propagation delay.
 */
@Component
public class EpochWatcher {

  private final EpochStore store;
  private final ConfigStreamHub hub;
  private long seen = -1;

  EpochWatcher(EpochStore store, ConfigStreamHub hub) {
    this.store = store;
    this.hub = hub;
  }

  @HeartbeatJob("live-epoch-watch")
  @Scheduled(fixedDelayString = "${kovil.live.poll-ms:1000}")
  public void tick() {
    poll();
  }

  /** Visible for tests, which drive the loop themselves. */
  void poll() {
    Epoch current = store.read();
    if (current.version() != seen) {
      seen = current.version();
      hub.publish(current);
    }
  }
}
