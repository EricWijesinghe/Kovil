package com.kovil.priceprotect.api;

import java.util.UUID;

/** Request and response bodies for the price-protection claim endpoint. */
public final class PriceProtectionDtos {

  private PriceProtectionDtos() {}

  public record ClaimRequest(UUID orderLineId) {}

  public record ClaimResult(
      UUID orderLineId, long creditKrw, long paidUnitPriceKrw, long currentUnitPriceKrw) {}
}
