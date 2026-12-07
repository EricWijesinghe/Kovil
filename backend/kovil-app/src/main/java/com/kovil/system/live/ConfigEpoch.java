package com.kovil.system.live;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Called by every writer of settings or flags. MANDATORY means the bump commits or rolls back
 * together with the write it describes, so no reader can see a value without its new epoch.
 */
@Service
public class ConfigEpoch {

  private final EpochStore store;

  public ConfigEpoch(EpochStore store) {
    this.store = store;
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public long bump(String key) {
    return store.bump(key).version();
  }
}
