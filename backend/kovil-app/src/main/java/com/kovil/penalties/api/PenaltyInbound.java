package com.kovil.penalties.api;

import java.time.Instant;

/**
 * Events other modules publish to raise a warning. Chat publishes ResponseDelayBreached when a
 * reply deadline is missed (the 24h deadline itself stays in chat). Order publishes SoldOutCancelled.
 */
public final class PenaltyInbound {

  private PenaltyInbound() {}

  public record ResponseDelayBreached(long sellerId, String threadRef, Instant breachedAt) {}

  public record SoldOutCancelled(long sellerId, String sellerOrderRef, Instant cancelledAt) {}
}
