package com.kovil.priceprotect.api;

import java.util.UUID;

/** Published inside the claim or return transaction; loyalty consumes them for points. */
public final class PriceProtectionEvents {

  private PriceProtectionEvents() {}

  public record Claimed(UUID claimId, long buyerId, long creditKrw) {}

  public record Reversed(UUID claimId, long buyerId, long creditKrw) {}
}
