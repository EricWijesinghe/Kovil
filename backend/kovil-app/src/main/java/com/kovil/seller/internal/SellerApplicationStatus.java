package com.kovil.seller.internal;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Seller grant lifecycle: REQUESTED -> VERIFYING -> APPROVED | REJECTED. Nothing else. */
enum SellerApplicationStatus {
  REQUESTED,
  VERIFYING,
  APPROVED,
  REJECTED;

  private static final Map<SellerApplicationStatus, Set<SellerApplicationStatus>> NEXT =
      new EnumMap<>(SellerApplicationStatus.class);

  static {
    NEXT.put(REQUESTED, EnumSet.of(VERIFYING));
    NEXT.put(VERIFYING, EnumSet.of(APPROVED, REJECTED));
    NEXT.put(APPROVED, EnumSet.noneOf(SellerApplicationStatus.class));
    NEXT.put(REJECTED, EnumSet.noneOf(SellerApplicationStatus.class));
  }

  boolean canMoveTo(SellerApplicationStatus to) {
    return NEXT.get(this).contains(to);
  }

  /** Returns {@code to} when the move is legal; otherwise throws ILLEGAL_TRANSITION (409). */
  SellerApplicationStatus moveTo(SellerApplicationStatus to) {
    if (!canMoveTo(to)) {
      throw SellerErrors.illegalTransition(name(), to.name());
    }
    return to;
  }

  boolean isOpen() {
    return this == REQUESTED || this == VERIFYING;
  }
}
