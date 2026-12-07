package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ReviewDetail;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff override of the suggested category while the product waits in review. */
@Service
public class ProductCategoryReviewService {

  private final ProductRepository products;
  private final CatalogQueryRepository queries;
  private final ProductCategorySuggestionRepository suggestions;
  private final ProductViews views;

  ProductCategoryReviewService(
      ProductRepository products,
      CatalogQueryRepository queries,
      ProductCategorySuggestionRepository suggestions,
      ProductViews views) {
    this.products = products;
    this.queries = queries;
    this.suggestions = suggestions;
    this.views = views;
  }

  @Transactional
  public ReviewDetail overrideCategory(UUID publicId, long reviewerId, UUID categoryPublicId) {
    if (categoryPublicId == null) {
      throw CatalogErrors.invalid("categoryId");
    }
    ProductRow row = products.findByPublicId(publicId, true).orElseThrow(CatalogErrors::notFound);
    if (row.status() != ProductStatus.PENDING_REVIEW) {
      throw CatalogErrors.illegalTransition(row.status().name(), "CATEGORY");
    }
    long categoryId =
        queries
            .categoryIdByPublicId(categoryPublicId)
            .orElseThrow(() -> CatalogErrors.invalid("categoryId"));
    products.setCategory(row.id(), categoryId);
    suggestions.recordOverride(row.id(), categoryId, reviewerId);
    return views.reviewDetail(
        products.findByPublicId(publicId, false).orElseThrow(CatalogErrors::notFound));
  }
}
