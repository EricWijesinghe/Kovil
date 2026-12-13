package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.CategorySuggestion;
import com.kovil.catalog.api.CatalogDtos.ReviewDetail;
import com.kovil.catalog.api.CatalogDtos.ReviewItem;
import com.kovil.catalog.api.CatalogDtos.SellerProduct;
import com.kovil.catalog.api.CatalogDtos.SizeReference;
import com.kovil.catalog.api.CatalogDtos.Variant;
import com.kovil.seller.api.SellerApi;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Maps product rows to seller and staff response shapes. Child rows are loaded per product. */
@Component
class ProductViews {

  private final ProductRepository products;
  private final CatalogQueryRepository queries;
  private final SellerApi sellers;
  private final ProductCategorySuggestionRepository suggestions;

  ProductViews(
      ProductRepository products,
      CatalogQueryRepository queries,
      SellerApi sellers,
      ProductCategorySuggestionRepository suggestions) {
    this.products = products;
    this.queries = queries;
    this.sellers = sellers;
    this.suggestions = suggestions;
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
        r.updatedAt(),
        r.takedownReason(),
        r.createdAt(),
        r.takenDownAt(),
        r.status() == ProductStatus.TAKEN_DOWN ? products.openSellerOrderCount(r.id()) : 0L,
        products.openDiscount(r.publicId()).orElse(null));
  }

  /** Seller user id for a seller profile public id (a-today 판매자 filter). */
  Optional<Long> sellerUserIdOf(UUID sellerProfileId) {
    return sellers.userIdOfProfile(sellerProfileId);
  }

  ReviewItem reviewItem(ProductRow r) {
    String shop = sellers.shopNameOf(r.sellerUserId()).orElse("");
    String thumb = products.images(r.id()).stream().findFirst().orElse(null);
    String category = queries.categoryName(r.categoryId(), r.sourceLocale()).orElse(null);
    return new ReviewItem(
        r.publicId(),
        r.title(),
        shop,
        r.priceKrw(),
        r.status().name(),
        r.submittedAt(),
        r.updatedAt(),
        thumb,
        category,
        r.sourceLocale(),
        sizeConversions(queries.sizeKind(r.categoryId()), products.variants(r.id())),
        products.translatedTitle(r.id(), translationLang(r.sourceLocale())).orElse(null));
  }

  /** The card pairs the original title with its translation: Korean listings show English. */
  static String translationLang(String sourceLocale) {
    return "en".equals(sourceLocale) ? "ko" : "en";
  }

  /** One reference row per distinct KR size the category's table knows; other sizes are skipped. */
  static List<SizeReference> sizeConversions(SizeConversion.SizeKind kind, List<Variant> variants) {
    return variants.stream()
        .map(Variant::size)
        .distinct()
        .map(size -> SizeConversion.lookup(kind, size))
        .flatMap(Optional::stream)
        .map(ref -> new SizeReference(ref.kr(), ref.us(), ref.eu(), ref.uk(), ref.jp()))
        .toList();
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
        r.sourceLocale(),
        suggestions
            .find(r.id(), r.sourceLocale())
            .map(
                s ->
                    new CategorySuggestion(
                        s.categoryId(), s.categoryName(), s.confidence(), s.source()))
            .orElse(null));
  }
}
