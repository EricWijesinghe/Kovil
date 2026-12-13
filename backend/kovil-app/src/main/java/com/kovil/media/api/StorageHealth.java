package com.kovil.media.api;

/**
 * Object-storage connection check for the developer console. One HEAD on a fixed key with the task
 * role; never reads or writes media.
 */
public interface StorageHealth {

  enum Result {
    OK,
    NOT_CONFIGURED,
    REJECTED,
    UNREACHABLE
  }

  /** True when a real store (not the fail-closed placeholder) is wired. */
  boolean configured();

  Result check();
}
