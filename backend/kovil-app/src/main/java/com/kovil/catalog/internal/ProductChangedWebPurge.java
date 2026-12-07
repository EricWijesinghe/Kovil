package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductApproved;
import com.kovil.catalog.api.ProductPriceChanged;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClientException;

/**
 * Purges web ISR pages after a product change commits. A failed purge never fails the business
 * transaction; the page then expires by its 300 s revalidate window.
 */
@Component
class ProductChangedWebPurge {

  private static final Logger LOG = LoggerFactory.getLogger(ProductChangedWebPurge.class);

  private final WebRevalidator revalidator;

  ProductChangedWebPurge(WebRevalidator revalidator) {
    this.revalidator = revalidator;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  void onApproved(ProductApproved event) {
    purge(event.productId());
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  void onPriceChanged(ProductPriceChanged event) {
    purge(event.productId());
  }

  private void purge(UUID productId) {
    try {
      revalidator.revalidateProduct(productId);
    } catch (RestClientException failed) {
      LOG.warn(
          "ISR purge failed for product {}; page expires at revalidate=300", productId, failed);
    }
  }
}
