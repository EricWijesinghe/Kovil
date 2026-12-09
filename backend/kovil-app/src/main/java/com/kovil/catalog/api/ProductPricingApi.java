package com.kovil.catalog.api;

import java.util.UUID;

/**
 * Port for promo's seller period discounts: read a seller's price and rewrite it. Implemented in
 * catalog.internal.
 */
public interface ProductPricingApi {

  /** Selling price and compare-at of a product the seller owns. 404 when it is not theirs. */
  ProductPrice priceOf(long sellerUserId, UUID productPublicId);

  /**
   * Writes the selling price and compare-at, bumps the product version and publishes {@link
   * ProductPriceChanged} in the caller's transaction. Caller owns the authorization.
   */
  void applyPrice(UUID productPublicId, long priceKrw, Long compareAtKrw);

  /**
   * Locks or unlocks seller price edits while a period discount is open. A locked product rejects
   * seller price PATCHes (409 PRICE_LOCKED) so the discount's restore cannot drop them.
   */
  void setPriceLocked(UUID productPublicId, boolean locked);

  record ProductPrice(long priceKrw, Long compareAtKrw) {}
}
