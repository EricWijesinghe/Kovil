package com.kovil.review.api;

import java.util.UUID;

/**
 * Outbound review events. Loyalty consumes them for review points; the earn and reclaim key is
 * (orderId, productId), one review per order item.
 */
public final class ReviewEvents {

  private ReviewEvents() {}

  /** paidKrw: what the buyer paid for this product's lines in the reviewed order (관-02 base). */
  public record ReviewPublished(
      long userId, UUID orderId, long productId, boolean withPhoto, int bodyLength, long paidKrw) {}

  public record ReviewDeleted(long userId, UUID orderId, long productId) {}

  /** A report was upheld: the review's points come back. Same key as a delete, so it posts once. */
  public record ReviewClawedBack(long userId, UUID orderId, long productId) {}

  /** Loyalty granted this review's earn. Review marks it so the buyer-facing label can show it. */
  public record ReviewRewarded(long userId, UUID orderId, long productId) {}
}
