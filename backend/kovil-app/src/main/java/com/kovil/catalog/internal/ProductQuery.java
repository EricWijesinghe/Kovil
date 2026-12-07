package com.kovil.catalog.internal;

/** Filters for the public LIVE listing. categoryId is the internal id of the subtree root. */
record ProductQuery(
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
}
