package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductPriceChanged;
import com.kovil.catalog.api.ProductPricingApi;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProductPricingService implements ProductPricingApi {

  private final ProductRepository products;
  private final ApplicationEventPublisher events;

  ProductPricingService(ProductRepository products, ApplicationEventPublisher events) {
    this.products = products;
    this.events = events;
  }

  @Override
  public ProductPrice priceOf(long sellerUserId, UUID productPublicId) {
    ProductRow row =
        products.findOwned(productPublicId, sellerUserId).orElseThrow(CatalogErrors::notFound);
    return new ProductPrice(row.priceKrw(), row.compareAtKrw());
  }

  @Override
  @Transactional
  public void applyPrice(UUID productPublicId, long priceKrw, Long compareAtKrw) {
    ProductRow row =
        products.findByPublicId(productPublicId, true).orElseThrow(CatalogErrors::notFound);
    products.updatePrice(row.id(), priceKrw, compareAtKrw);
    if (priceKrw != row.priceKrw()) {
      events.publishEvent(
          new ProductPriceChanged(productPublicId, row.priceKrw(), priceKrw, compareAtKrw));
    }
  }

  @Override
  @Transactional
  public void setPriceLocked(UUID productPublicId, boolean locked) {
    products.setPriceLocked(productPublicId, locked);
  }
}
