package com.kovil.review.api;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Verified-purchase checks. Implemented by the order module over its own tables. */
public interface ReviewPurchasePort {

  /**
   * The buyer's newest order line for the product whose seller order is DELIVERED or
   * PURCHASE_CONFIRMED.
   */
  Optional<DeliveredPurchase> findDeliveredPurchase(long buyerId, UUID productPublicId);

  /** Products the buyer has a DELIVERED or PURCHASE_CONFIRMED line for, newest delivery first. */
  List<DeliveredProduct> deliveredProducts(long buyerId);

  /** paidKrw: the line total of this product in that seller order. */
  record DeliveredPurchase(UUID orderId, UUID sellerOrderId, long paidKrw) {}

  record DeliveredProduct(UUID productId, String title, long priceKrw, Instant deliveredAt) {}
}
