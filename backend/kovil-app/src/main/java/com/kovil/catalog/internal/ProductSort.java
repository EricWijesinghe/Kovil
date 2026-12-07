package com.kovil.catalog.internal;

/** Public listing sort. Each entry fixes the ORDER BY column, direction and keyset comparison. */
enum ProductSort {
  NEWEST("p.created_at", "DESC", "<"),
  PRICE_ASC("p.price_krw", "ASC", ">"),
  PRICE_DESC("p.price_krw", "DESC", "<");

  private final String column;
  private final String direction;
  private final String keysetOp;

  ProductSort(String column, String direction, String keysetOp) {
    this.column = column;
    this.direction = direction;
    this.keysetOp = keysetOp;
  }

  String orderBy() {
    return column;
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
