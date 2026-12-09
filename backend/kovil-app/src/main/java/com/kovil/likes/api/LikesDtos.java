package com.kovil.likes.api;

import java.time.Instant;
import java.util.UUID;

/** Response bodies for wishlist, follow and feed endpoints. Lists use shared CursorPage. */
public final class LikesDtos {

  private LikesDtos() {}

  /** Product like state for the heart button. likeCount is the denormalized product counter. */
  public record LikeState(UUID productId, boolean liked, long likeCount) {}

  /** Back-in-stock alert state for one product. */
  public record StockAlertState(UUID productId, boolean subscribed) {}

  /** Shop follow state. followerCount is the denormalized shop counter. */
  public record FollowState(UUID shopId, boolean following, long followerCount) {}

  public record LikedProduct(
      UUID productId,
      String title,
      long priceKrw,
      String status,
      long likeCount,
      Instant likedAt,
      Long compareAtKrw,
      String thumbnailUrl,
      boolean soldOut) {}

  /** Number of products on the caller's wishlist (profile counter). */
  public record LikeCount(long count) {}

  public record FollowedShop(
      UUID shopId, String shopName, long followerCount, Instant followedAt) {}

  /** A live product from a followed shop. */
  public record FeedItem(
      UUID productId, String title, long priceKrw, UUID shopId, String shopName) {}
}
