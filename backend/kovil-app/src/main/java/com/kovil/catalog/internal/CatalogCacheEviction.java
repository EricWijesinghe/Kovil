package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductApproved;
import com.kovil.catalog.api.ProductPriceChanged;
import com.kovil.catalog.api.ProductTakenDown;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Evicts cached product detail after the change commits, so no reader repopulates from old data.
 */
@Component
class CatalogCacheEviction {

  private final CatalogCache cache;

  CatalogCacheEviction(CatalogCache cache) {
    this.cache = cache;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  void onApproved(ProductApproved event) {
    cache.evictProduct(event.productId());
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  void onTakenDown(ProductTakenDown event) {
    cache.evictProduct(event.productId());
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  void onPriceChanged(ProductPriceChanged event) {
    cache.evictProduct(event.productId());
  }
}
