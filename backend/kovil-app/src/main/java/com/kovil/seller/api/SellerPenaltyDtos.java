package com.kovil.seller.api;

import java.time.Instant;
import java.util.List;

/** Warning history and exposure status shown in the seller notices screen (S-31). */
public final class SellerPenaltyDtos {

  private SellerPenaltyDtos() {}

  /** kind is SOLD_OUT_WARNING or RESPONSE_DELAY_WARNING. */
  public record WarningView(long id, String kind, Instant createdAt) {}

  /** {@code exposureBlockedUntil} is set while new product exposure is limited, null otherwise. */
  public record PenaltyView(
      List<WarningView> warnings, int cumulative, Instant exposureBlockedUntil) {}
}
