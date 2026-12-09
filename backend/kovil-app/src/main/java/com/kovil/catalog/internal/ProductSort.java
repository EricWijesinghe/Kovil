package com.kovil.catalog.internal;

/**
 * Public listing sort. Each entry fixes direction and keyset comparison; the sort value per row
 * comes from {@link ProductSearchSql#sortValue}.
 */
enum ProductSort {
  RELEVANCE("DESC", "<"),
  NEWEST("DESC", "<"),
  PRICE_ASC("ASC", ">"),
  PRICE_DESC("DESC", "<"),
  POPULAR("DESC", "<"),
  REVIEWS("DESC", "<");

  private final String direction;
  private final String keysetOp;

  ProductSort(String direction, String keysetOp) {
    this.direction = direction;
    this.keysetOp = keysetOp;
  }

  String direction() {
    return direction;
  }

  String keysetOp() {
    return keysetOp;
  }

  static ProductSort parse(String value) {
    if (value == null) {
      return NEWEST;
    }
    try {
      return valueOf(value);
    } catch (IllegalArgumentException ex) {
      throw CatalogErrors.invalid("sort");
    }
  }
}
