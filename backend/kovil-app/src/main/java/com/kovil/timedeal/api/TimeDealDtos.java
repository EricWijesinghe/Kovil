package com.kovil.timedeal.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response bodies for time deals. Money is whole KRW. */
public final class TimeDealDtos {

  private TimeDealDtos() {}

  /** One SKU inside a deal. {@code remaining} is stock cap minus reserved and sold units. */
  public record ItemView(
      UUID skuPublicId,
      String productTitle,
      long regularPriceKrw,
      long dealPriceKrw,
      int stockCap,
      int remaining,
      int perUserLimit) {}

  /** A deal with its items. {@code serverTime} lets the client run the countdown without drift. */
  public record DealView(
      UUID id,
      String title,
      String status,
      Instant startsAt,
      Instant endsAt,
      Instant serverTime,
      List<ItemView> items) {}

  public record CreateDealRequest(String title, Instant startsAt, Instant endsAt) {}

  public record AddItemRequest(
      UUID skuPublicId, long dealPriceKrw, int stockCap, int perUserLimit) {}
}
