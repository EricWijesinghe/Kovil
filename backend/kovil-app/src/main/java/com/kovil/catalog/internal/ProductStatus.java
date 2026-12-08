package com.kovil.catalog.internal;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Product lifecycle. Illegal transitions throw ILLEGAL_TRANSITION (409). */
enum ProductStatus {
  DRAFT,
  PENDING_REVIEW,
  REJECTED,
  LIVE,
  PAUSED,
  DELISTED,
  TAKEN_DOWN;

  private static final Map<ProductStatus, Set<ProductStatus>> NEXT =
      new EnumMap<>(ProductStatus.class);

  static {
    NEXT.put(DRAFT, EnumSet.of(PENDING_REVIEW));
    NEXT.put(REJECTED, EnumSet.of(PENDING_REVIEW));
    NEXT.put(PENDING_REVIEW, EnumSet.of(LIVE, REJECTED));
    NEXT.put(LIVE, EnumSet.of(PAUSED, DELISTED, TAKEN_DOWN));
    NEXT.put(PAUSED, EnumSet.of(LIVE, DELISTED, TAKEN_DOWN));
    NEXT.put(DELISTED, EnumSet.noneOf(ProductStatus.class));
    NEXT.put(TAKEN_DOWN, EnumSet.of(PENDING_REVIEW)); // seller fixes and re-registers
  }

  boolean canMoveTo(ProductStatus to) {
    return NEXT.get(this).contains(to);
  }

  ProductStatus moveTo(ProductStatus to) {
    if (!canMoveTo(to)) {
      throw CatalogErrors.illegalTransition(name(), to.name());
    }
    return to;
  }

  /**
   * Sellers may edit (and submit) only DRAFT, REJECTED or TAKEN_DOWN; LIVE edits go through review.
   */
  boolean isSellerEditable() {
    return this == DRAFT || this == REJECTED || this == TAKEN_DOWN;
  }

  /** Price and stock stay editable on a live or stopped (PAUSED) product. */
  boolean isStockPriceEditable() {
    return isSellerEditable() || this == LIVE || this == PAUSED;
  }
}
