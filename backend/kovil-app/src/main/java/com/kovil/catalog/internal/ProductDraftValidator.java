package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ColorChoice;
import com.kovil.catalog.api.CatalogDtos.ProductDraft;
import com.kovil.catalog.api.CatalogDtos.ProductPatch;
import com.kovil.catalog.api.CatalogDtos.SizeRow;
import com.kovil.catalog.api.CatalogDtos.StockPatch;
import com.kovil.catalog.api.CatalogDtos.VariantDraft;
import com.kovil.catalog.api.CatalogDtos.VariantStock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Contract limits for product drafts and patches. Throws VALIDATION_FAILED on the first breach. */
final class ProductDraftValidator {

  private static final Set<String> FITS = Set.of("slim", "regular", "relaxed", "oversized");
  static final int MAX_TITLE = 200;
  static final int MAX_DESCRIPTION = 10_000;
  private static final int MAX_BRAND = 100;
  private static final int MAX_VARIANTS = 200;
  private static final int MAX_SIZE_CHART = 50;
  private static final int MAX_IMAGES = 20;
  private static final int MAX_SIZE = 16;
  private static final int MAX_COLOR = 32;
  private static final int MAX_COLOR_NAME = 40;
  private static final int MAX_STOCK = 1_000_000;
  private static final int MAX_URL = 2048;
  private static final int MAX_MODEL_INFO = 500;

  private ProductDraftValidator() {}

  static void validateDraft(ProductDraft d) {
    if (d == null) {
      throw CatalogErrors.invalid("body required");
    }
    requireText(d.title(), MAX_TITLE, "title");
    optionalText(d.description(), MAX_DESCRIPTION, "description");
    optionalText(d.brand(), MAX_BRAND, "brand");
    optionalText(d.modelInfo(), MAX_MODEL_INFO, "modelInfo");
    require(d.categoryId() != null, "categoryId");
    require(d.fit() != null && FITS.contains(d.fit()), "fit");
    require(d.originCountry() == null || d.originCountry().matches("[A-Z]{2}"), "originCountry");
    validatePrice(d.priceKrw(), d.compareAtKrw());
    validateDraftVariants(d.variants());
    validateSizeChart(d.sizeChart());
    validateImages(d.images());
  }

  /** Merges a patch over the current values, then re-checks the merged price pair and variants. */
  static void validatePatch(ProductPatch p, long currentPrice, Long currentCompare) {
    if (p == null) {
      throw CatalogErrors.invalid("body required");
    }
    if (p.title() != null) {
      requireText(p.title(), MAX_TITLE, "title");
    }
    optionalText(p.description(), MAX_DESCRIPTION, "description");
    optionalText(p.modelInfo(), MAX_MODEL_INFO, "modelInfo");
    optionalText(p.brand(), MAX_BRAND, "brand");
    require(p.fit() == null || FITS.contains(p.fit()), "fit");
    long price = p.priceKrw() != null ? p.priceKrw() : currentPrice;
    Long compare = p.compareAtKrw() != null ? p.compareAtKrw() : currentCompare;
    validatePrice(price, compare);
    validateSizeChart(p.sizeChart());
    validateImages(p.images());
    if (p.variants() != null) {
      validateVariants(p.variants());
    }
    if (p.sizeChart() != null) {
      validateSizeChart(p.sizeChart());
    }
    validateColor(p.color());
  }

  /**
   * Null or a cleared choice passes; a code must be a standard colour; a free name needs its link.
   */
  static void validateColor(ColorChoice c) {
    if (c == null || (c.code() == null && (c.name() == null || c.name().isBlank()))) {
      return;
    }
    require(c.code() != null && ColorStandard.fromCode(c.code()).isPresent(), "color.code");
    require(c.name() == null || c.name().length() <= MAX_COLOR_NAME, "color.name");
  }

  /** Each option id appears once; stock is bounded like a draft variant. */
  static void validateStockPatch(StockPatch p) {
    require(p != null && p.variants() != null && !p.variants().isEmpty(), "variants");
    require(p.variants().size() <= MAX_VARIANTS, "variants");
    Set<UUID> seen = new HashSet<>();
    for (VariantStock v : p.variants()) {
      require(v != null && v.id() != null && seen.add(v.id()), "variant.id");
      require(v.stock() >= 0 && v.stock() <= MAX_STOCK, "variant.stock");
    }
  }

  static void validatePrice(long price, Long compare) {
    require(price > 0, "priceKrw");
    require(compare == null || compare >= price, "compareAtKrw");
  }

  /** A draft may start without options; the submit check requires at least one (S-13). */
  static void validateDraftVariants(List<VariantDraft> variants) {
    require(variants != null, "variants");
    if (!variants.isEmpty()) {
      validateVariants(variants);
    }
  }

  static void validateVariants(List<VariantDraft> variants) {
    require(variants != null && !variants.isEmpty() && variants.size() <= MAX_VARIANTS, "variants");
    Set<String> seen = new HashSet<>();
    for (VariantDraft v : variants) {
      requireText(v.size(), MAX_SIZE, "variant.size");
      requireText(v.color(), MAX_COLOR, "variant.color");
      require(v.stock() >= 0 && v.stock() <= MAX_STOCK, "variant.stock");
      require(seen.add(v.size() + "\u0000" + v.color()), "variant duplicate");
    }
  }

  private static void validateSizeChart(List<SizeRow> chart) {
    if (chart == null) {
      return;
    }
    require(chart.size() <= MAX_SIZE_CHART, "sizeChart");
    Set<String> seen = new HashSet<>();
    for (SizeRow row : chart) {
      requireText(row.size(), MAX_SIZE, "sizeChart.size");
      require(seen.add(row.size()), "sizeChart duplicate");
      require(
          nonNegative(row.chestCm())
              && nonNegative(row.waistCm())
              && nonNegative(row.lengthCm())
              && nonNegative(row.shoulderCm())
              && nonNegative(row.sleeveCm()),
          "sizeChart measurement");
    }
  }

  /**
   * S-07: every size row needs chest, length, shoulder and sleeve before submit. An empty chart (no
   * sizes registered) passes. Checked on the saved rows, not the client's draft. shortcut: an empty
   * chart is accepted server-side, the wizard still asks for at least one size; require a chart per
   * category once category rules carry size requirements.
   */
  static void requireMeasurements(List<SizeRow> chart) {
    for (SizeRow row : chart) {
      require(
          row.chestCm() != null
              && row.lengthCm() != null
              && row.shoulderCm() != null
              && row.sleeveCm() != null,
          "sizeChart measurement required");
    }
  }

  private static boolean nonNegative(java.math.BigDecimal v) {
    return v == null || v.signum() >= 0;
  }

  private static void validateImages(List<String> images) {
    if (images == null) {
      return;
    }
    require(images.size() <= MAX_IMAGES, "images");
    for (String url : images) {
      require(url != null && url.length() <= MAX_URL && url.matches("https?://\\S+"), "images");
    }
  }

  private static void requireText(String value, int max, String field) {
    require(value != null && !value.isBlank() && value.length() <= max, field);
  }

  private static void optionalText(String value, int max, String field) {
    require(value == null || value.length() <= max, field);
  }

  private static void require(boolean ok, String field) {
    if (!ok) {
      throw CatalogErrors.invalid("invalid " + field);
    }
  }
}
