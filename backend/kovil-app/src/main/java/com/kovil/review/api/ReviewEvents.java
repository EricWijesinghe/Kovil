package com.kovil.review.api;

import java.util.UUID;

/**
 * Outbound review events. Loyalty consumes them for review points; the earn and reclaim key is
 * (orderId, productId), one review per order item.
 */
public final class ReviewEvents {

  private ReviewEvents() {}

  public record ReviewPublished(
      long userId, UUID orderId, long productId, boolean withPhoto, int bodyLength) {}

  public record ReviewDeleted(long userId, UUID orderId, long productId) {}
}
