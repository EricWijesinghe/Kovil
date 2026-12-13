package com.kovil.catalog.api;

import com.kovil.seller.api.SellerIdentityView;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response shapes for the catalog module (openapi.yaml schemas). */
public final class CatalogDtos {

  private CatalogDtos() {}

  public record Category(
      UUID id,
      String slug,
      String name,
      String icon,
      String coverImageKey,
      String coverImageUrl,
      List<Category> children) {}

  public record CategoryList(List<Category> items) {}

  public record ListRequest(
      UUID categoryId,
      String q,
      String fit,
      String size,
      Long minPriceKrw,
      Long maxPriceKrw,
      String sort,
      String cursor,
      Integer limit,
      String lang,
      String color,
      boolean freeShipping,
      boolean facets,
      boolean exact) {

    public ListRequest(
        UUID categoryId,
        String q,
        String fit,
        String size,
        Long minPriceKrw,
        Long maxPriceKrw,
        String sort,
        String cursor,
        Integer limit,
        String lang) {
      this(
          categoryId,
          q,
          fit,
          size,
          minPriceKrw,
          maxPriceKrw,
          sort,
          cursor,
          limit,
          lang,
          null,
          false,
          false,
          false);
    }
  }

  /**
   * Listing page. facets is null unless requested on the first page. didYouMean is set when a typo
   * fix produced the results; similar lists popular items when a search found nothing.
   */
  public record ProductListPage(
      List<ProductSummary> items,
      String nextCursor,
      Facets facets,
      String didYouMean,
      List<ProductSummary> similar) {

    public ProductListPage(List<ProductSummary> items, String nextCursor, Facets facets) {
      this(items, nextCursor, facets, null, List.of());
    }
  }

  public record Facets(
      List<FacetCount> sizes,
      List<FacetCount> colors,
      List<FacetCount> fits,
      List<FacetCount> categories) {}

  public record FacetCount(String value, long count) {}

  public record ProductSummary(
      UUID id,
      String title,
      String brand,
      long priceKrw,
      Long compareAtKrw,
      String thumbnailUrl,
      boolean isNew,
      boolean isBest) {}

  /** colorCode is the standard list code for a recognised colour name, null for free names. */
  public record Variant(UUID id, String size, String color, String colorCode, int stock) {}

  public record SizeRow(
      String size,
      BigDecimal chestCm,
      BigDecimal waistCm,
      BigDecimal lengthCm,
      BigDecimal shoulderCm,
      BigDecimal sleeveCm) {}

  /** Reference size in the other systems for a Korean size; shown as "for reference". */
  public record SizeReference(String size, String us, String eu, String uk, String jp) {}

  public record ProductDetail(
      UUID id,
      String title,
      String brand,
      String category,
      long priceKrw,
      Long compareAtKrw,
      String fit,
      String originCountry,
      List<String> images,
      List<Variant> variants,
      List<SizeRow> sizeChart,
      List<SizeReference> sizeReference,
      SellerIdentityView seller,
      long shippingKrw,
      Long freeShippingMinKrw,
      boolean isNew,
      boolean isBest,
      String description,
      String originalTitle,
      String originalDescription,
      List<String> originalImages,
      boolean originalAvailable,
      Cosmetics cosmetics) {}

  /**
   * Cosmetics labelling (C-27). Ingredients are the translated list when the buyer's language has
   * one, else the Korean original; originalIngredients is always the Korean text.
   */
  public record Cosmetics(
      String ingredients, String originalIngredients, String expiryPeriod, String manufacturer) {}

  /** The open period discount on a product (scheduled or active), shown in the seller list. */
  public record DiscountSummary(int percent, Instant endsAt) {}

  public record SellerProduct(
      UUID id,
      String title,
      String brand,
      String category,
      long priceKrw,
      Long compareAtKrw,
      String fit,
      String originCountry,
      List<String> images,
      List<Variant> variants,
      List<SizeRow> sizeChart,
      String description,
      String status,
      String reviewNote,
      String version,
      Instant updatedAt,
      String takedownReason,
      Instant createdAt,
      Instant takenDownAt,
      long openOrderCount,
      DiscountSummary activeDiscount,
      UUID categoryId,
      ShippingOptions shipping) {}

  /**
   * Per-product 발송 기한 and 배송비 (registration step 1). A null field means the store default;
   * shipDueDays may only extend it (2-7 business days after payment).
   */
  public record ShippingOptions(Integer shipDueDays, Long shippingFeeKrw) {
    public static final ShippingOptions STORE_DEFAULT = new ShippingOptions(null, null);
  }

  public record VariantDraft(String size, String color, int stock) {}

  public record ProductDraft(
      String title,
      String description,
      String brand,
      UUID categoryId,
      long priceKrw,
      Long compareAtKrw,
      String fit,
      String originCountry,
      List<VariantDraft> variants,
      List<SizeRow> sizeChart,
      List<String> images,
      ShippingOptions shipping) {}

  /**
   * Standard colour choice. Null code with null name clears the colour; a free name needs a code
   * (the link to a standard colour), so an unlinked name is rejected.
   */
  public record ColorChoice(String code, String name) {}

  /**
   * Draft edit. Null fields keep the current value; a non-null sizeChart, color, images or shipping
   * replaces it. categoryId moves a draft to another category.
   */
  public record ProductPatch(
      String title,
      String description,
      Long priceKrw,
      Long compareAtKrw,
      List<VariantDraft> variants,
      List<SizeRow> sizeChart,
      ColorChoice color,
      List<String> images,
      String brand,
      String fit,
      UUID categoryId,
      ShippingOptions shipping) {

    /** Patch without category or shipping changes. */
    public ProductPatch(
        String title,
        String description,
        Long priceKrw,
        Long compareAtKrw,
        List<VariantDraft> variants,
        List<SizeRow> sizeChart,
        ColorChoice color,
        List<String> images,
        String brand,
        String fit) {
      this(
          title,
          description,
          priceKrw,
          compareAtKrw,
          variants,
          sizeChart,
          color,
          images,
          brand,
          fit,
          null,
          null);
    }
  }

  /**
   * Seller edit of one language's product text. Null keeps; blank reverts that field to machine
   * text.
   */
  public record TranslationPatch(String title, String description) {}

  /** Seller's view of one language: Korean source, machine text and seller edit per field. */
  public record TranslationView(
      String lang,
      String titleSource,
      String titleAuto,
      String titleEdited,
      String descriptionSource,
      String descriptionAuto,
      String descriptionEdited) {}

  /**
   * Image translation status: TRANSLATED (done), UNAVAILABLE (needs check), SKIPPED, or null (not
   * yet).
   */
  public record ImageTranslation(
      long imageId, String sourceUrl, String translatedUrl, String status) {}

  /** Korean size to US/EU/UK/JP reference range (for reference only). */
  public record SizeConversionRow(String kr, String us, String eu, String uk, String jp) {}

  /** Price edit on a live product. Null fields keep the current value. */
  public record PricePatch(Long priceKrw, Long compareAtKrw) {}

  /** Per-option stock edit; {@code id} is the variant's public id. */
  public record VariantStock(UUID id, int stock) {}

  public record StockPatch(List<VariantStock> variants) {}

  /**
   * {@code thumbnailUrl} and {@code categoryName} may be null; {@code sourceLocale} is the seller's
   * language.
   */
  public record ReviewItem(
      UUID id,
      String title,
      String shopName,
      long priceKrw,
      String status,
      Instant submittedAt,
      Instant updatedAt,
      String thumbnailUrl,
      String categoryName,
      String sourceLocale,
      List<SizeReference> sizeConversions) {}

  public record ReviewDetail(
      UUID id,
      String title,
      String shopName,
      long priceKrw,
      String status,
      Instant submittedAt,
      Instant updatedAt,
      String description,
      List<String> images,
      String sourceLocale,
      CategorySuggestion categorySuggestion) {}

  /** Auto-categorization suggestion; confidence in [0,1], source RULES or EMBEDDING. */
  public record CategorySuggestion(
      UUID categoryId, String categoryName, double confidence, String source) {}

  public record CategoryOverrideRequest(UUID categoryId) {}

  public record ApproveRequest(String version) {}

  public record TakedownRequest(TakedownReason reason, String memo) {}

  public record RejectRequest(String reason) {}

  /**
   * Review-screen tab counts: products registered or edited on the day, and products with an open
   * report.
   */
  public record ReviewTabCounts(long registered, long edited, long reported) {}
}
