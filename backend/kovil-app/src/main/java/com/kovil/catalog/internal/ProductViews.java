package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ReviewDetail;
import com.kovil.catalog.api.CatalogDtos.ReviewItem;
import com.kovil.catalog.api.CatalogDtos.SellerProduct;
import com.kovil.seller.api.SellerApi;
import org.springframework.stereotype.Component;

/** Maps product rows to seller and staff response shapes. Child rows are loaded per product. */
@Component
class ProductViews {

  private final ProductRepository products;
  private final CatalogQueryRepository queries;
  private final SellerApi sellers;

  ProductViews(ProductRepository products, CatalogQueryRepository queries, SellerApi sellers) {
    this.products = products;
    this.queries = queries;
    this.sellers = sellers;
  }

  SellerProduct sellerProduct(ProductRow r) {
    String category = queries.categoryName(r.categoryId(), r.sourceLocale()).orElse("");
    return new SellerProduct(
        r.publicId(),
        r.title(),
        r.brand(),
        category,
        r.priceKrw(),
        r.compareAtKrw(),
        r.fit(),
        r.originCountry(),
        products.images(r.id()),
        products.variants(r.id()),
        products.sizeChart(r.id()),
        r.description(),
        r.status().name(),
        r.reviewNote(),
        String.valueOf(r.version()),
        r.updatedAt());
  }

  ReviewItem reviewItem(ProductRow r) {
    String shop = sellers.shopNameOf(r.sellerUserId()).orElse("");
    return new ReviewItem(
        r.publicId(),
        r.title(),
        shop,
        r.priceKrw(),
        r.status().name(),
        r.submittedAt(),
        r.updatedAt());
  }

  ReviewDetail reviewDetail(ProductRow r) {
    ReviewItem item = reviewItem(r);
    return new ReviewDetail(
        item.id(),
        item.title(),
        item.shopName(),
        item.priceKrw(),
        item.status(),
        item.submittedAt(),
        item.updatedAt(),
        r.description(),
        products.images(r.id()),
        r.sourceLocale());
  }
}
