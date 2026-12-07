package com.kovil.system.live;

/** The settings epoch: a monotonic version plus the key changed by the write that produced it. */
public record Epoch(long version, String key) {

  public static final Epoch ZERO = new Epoch(0, null);
}
