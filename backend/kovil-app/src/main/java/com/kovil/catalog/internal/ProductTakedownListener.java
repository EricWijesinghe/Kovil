package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.TakedownRequest;
import com.kovil.catalog.api.TakedownReason;
import com.kovil.trust.api.ProductTakedownRequested;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Runs trust-upheld product takedowns through the staff takedown path (same tx, same notice). */
@Component
class ProductTakedownListener {

  private final ProductReviewService reviews;

  ProductTakedownListener(ProductReviewService reviews) {
    this.reviews = reviews;
  }

  @EventListener
  void onRequested(ProductTakedownRequested event) {
    reviews.takeDownFromReport(
        event.productPublicId(),
        event.reviewerId(),
        new TakedownRequest(parseReason(event.reason()), event.memo()));
  }

  private static TakedownReason parseReason(String code) {
    try {
      return TakedownReason.valueOf(code);
    } catch (IllegalArgumentException | NullPointerException e) {
      throw CatalogErrors.invalid("reason");
    }
  }
}
