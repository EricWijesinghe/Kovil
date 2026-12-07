package com.kovil.catalog.internal;

/** Filters for the public LIVE listing. categoryId is the internal id of the subtree root. */
record ProductQuery(
    Long categoryId,
    String text,
    String fit,
    String size,
    Long minPrice,
    Long maxPrice,
    ProductSort sort,
    String lang) {}
