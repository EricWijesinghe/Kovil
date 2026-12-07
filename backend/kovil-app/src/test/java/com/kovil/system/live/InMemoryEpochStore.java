package com.kovil.system.live;

import java.util.concurrent.atomic.AtomicReference;

/** Stands in for the shared system_settings row, so two watchers can share one epoch. */
class InMemoryEpochStore implements EpochStore {

  private final AtomicReference<Epoch> current = new AtomicReference<>(Epoch.ZERO);

  @Override
  public Epoch read() {
    return current.get();
  }

  @Override
  public Epoch bump(String key) {
    return current.updateAndGet(epoch -> new Epoch(epoch.version() + 1, key));
  }
}
