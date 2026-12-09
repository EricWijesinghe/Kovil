package com.kovil.catalog.api;

import java.util.UUID;

/**
 * Published in the same transaction as a seller price edit. newCompareAtKrw is the compare-at price
 * after the edit (null when none). Consumers: price-protection, wishlist price-drop alerts.
 */
public record ProductPriceChanged(
    UUID productId, long oldPriceKrw, long newPriceKrw, Long newCompareAtKrw) {

  public ProductPriceChanged(UUID productId, long oldPriceKrw, long newPriceKrw) {
    this(productId, oldPriceKrw, newPriceKrw, null);
  }
}
