package com.kovil.catalog.internal;

/**
 * Filters for the public LIVE listing. categoryId is the internal id of the subtree root.
 * freeShipMinKrw is the resolved shipping.free_threshold_krw.
 */
record ProductQuery(
    Long categoryId,
    String text,
    String fit,
    String size,
    String color,
    Long minPrice,
    Long maxPrice,
    boolean freeShipping,
    long freeShipMinKrw,
    ProductSort sort,
    String lang) {

  /** Mirrors the shipping.free_threshold_krw default. Live requests carry the resolved value. */
  static final long DEFAULT_FREE_SHIP_MIN_KRW = 50_000L;

  /** Same filters with a different text (typo-corrected retry). */
  ProductQuery withText(String next) {
    return new ProductQuery(
        categoryId,
        next,
        fit,
        size,
        color,
        minPrice,
        maxPrice,
        freeShipping,
        freeShipMinKrw,
        sort,
        lang);
  }

  ProductQuery(
      Long categoryId,
      String text,
      String fit,
      String size,
      Long minPrice,
      Long maxPrice,
      ProductSort sort,
      String lang) {
    this(categoryId, text, fit, size, null, minPrice, maxPrice, false, sort, lang);
  }

  ProductQuery(
      Long categoryId,
      String text,
      String fit,
      String size,
      String color,
      Long minPrice,
      Long maxPrice,
      boolean freeShipping,
      ProductSort sort,
      String lang) {
    this(
        categoryId,
        text,
        fit,
        size,
        color,
        minPrice,
        maxPrice,
        freeShipping,
        DEFAULT_FREE_SHIP_MIN_KRW,
        sort,
        lang);
  }
}
