package com.kovil.promo.api;

import java.time.Instant;
import java.util.UUID;

/** Seller period discount wire types. */
public final class PeriodDiscountDtos {

  private PeriodDiscountDtos() {}

  public record CreateRequest(int percent, Instant startsAt, Instant endsAt) {}

  /**
   * {@code prePriceKrw} is the fixed pre-discount price; {@code discountedPriceKrw} applies while
   * ACTIVE.
   */
  public record View(
      UUID id,
      UUID productId,
      int percent,
      long prePriceKrw,
      long discountedPriceKrw,
      Instant startsAt,
      Instant endsAt,
      String status) {}
}
