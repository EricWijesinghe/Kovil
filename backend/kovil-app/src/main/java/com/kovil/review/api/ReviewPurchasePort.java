package com.kovil.review.api;

import java.util.Optional;
import java.util.UUID;

/** Verified-purchase check. Implemented by the order module over its own tables. */
public interface ReviewPurchasePort {

  /**
   * The buyer's newest order line for the product whose seller order is DELIVERED or
   * PURCHASE_CONFIRMED.
   */
  Optional<DeliveredPurchase> findDeliveredPurchase(long buyerId, UUID productPublicId);

  record DeliveredPurchase(UUID orderId, UUID sellerOrderId) {}
}
