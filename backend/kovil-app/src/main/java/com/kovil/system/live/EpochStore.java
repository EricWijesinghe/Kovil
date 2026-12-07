package com.kovil.system.live;

/** Storage for the settings epoch. Production is JDBC; tests use an in-memory store. */
public interface EpochStore {

  Epoch read();

  /** Increments the epoch and records the changed key, in the caller's transaction. */
  Epoch bump(String key);
}
