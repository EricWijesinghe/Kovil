package com.kovil.recs.api;

import java.util.List;
import java.util.UUID;

/** Request and response shapes for related products and the home feed. */
public final class RecsDtos {

  private RecsDtos() {}

  public record RelatedItem(
      UUID id, String title, long priceKrw, String thumbnailUrl, String source) {}

  public record RelatedList(List<RelatedItem> items) {}

  /** Home feed row. source is RANKED or EXPLORATION (the Discover tile). */
  public record FeedItem(
      UUID id,
      String title,
      String brand,
      long priceKrw,
      Long compareAtKrw,
      String thumbnailUrl,
      boolean isNew,
      boolean isBest,
      String source) {}

  /** Cursor page; nextCursor null on the last page. */
  public record FeedPage(List<FeedItem> items, String nextCursor) {}

  /** Admin recommendation tuning (A-24). Weights w1-w4 must sum to 1. */
  public record RecoWeightsDto(
      double preference,
      double season,
      double recency,
      double popularity,
      int exploreEvery,
      int newExposureDays) {}
}
