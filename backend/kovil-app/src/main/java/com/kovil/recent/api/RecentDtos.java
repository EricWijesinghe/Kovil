package com.kovil.recent.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire shapes for recently viewed products. Money is KRW as a whole-number long. */
public final class RecentDtos {

  private RecentDtos() {}

  public record RecentCard(UUID id, String title, long priceKrw, String thumbnailUrl) {}

  public record RecentList(List<RecentCard> items) {}

  public record RecentMergeItem(UUID productId, Instant viewedAt) {}

  public record RecentMerge(List<RecentMergeItem> items) {}
}
