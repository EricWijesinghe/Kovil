package com.kovil.review.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Verified-purchase check. The order module is meant to implement this (read side of its own
 * tables). Until it does, {@code review.internal.JdbcReviewPurchaseAdapter} answers with read-only
 * SQL.
 */
public interface ReviewPurchasePort {

  /**
   * The buyer's newest order line for the product whose seller order is DELIVERED or
   * PURCHASE_CONFIRMED.
   */
  Optional<DeliveredPurchase> findDeliveredPurchase(long buyerId, UUID productPublicId);

  record DeliveredPurchase(UUID orderId, UUID sellerOrderId) {}
}
