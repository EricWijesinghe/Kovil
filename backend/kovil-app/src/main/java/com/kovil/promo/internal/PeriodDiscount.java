package com.kovil.promo.internal;

import java.time.Instant;
import java.util.UUID;

/** One seller period discount. {@code priorCompareAtKrw} is restored when the discount closes. */
record PeriodDiscount(
    UUID id,
    UUID productPublicId,
    long sellerUserId,
    int percent,
    long prePriceKrw,
    Long priorCompareAtKrw,
    Instant startsAt,
    Instant endsAt,
    String status) {

  static final String SCHEDULED = "SCHEDULED";
  static final String ACTIVE = "ACTIVE";
  static final String ENDED = "ENDED";
  static final String CANCELLED = "CANCELLED";

  boolean isOpen() {
    return SCHEDULED.equals(status) || ACTIVE.equals(status);
  }

  PeriodDiscount withStatus(String next) {
    return new PeriodDiscount(
        id,
        productPublicId,
        sellerUserId,
        percent,
        prePriceKrw,
        priorCompareAtKrw,
        startsAt,
        endsAt,
        next);
  }
}
