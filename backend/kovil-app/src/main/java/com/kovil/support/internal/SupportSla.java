package com.kovil.support.internal;

import com.kovil.support.api.SupportCategory;
import java.time.Duration;
import java.time.Instant;

/**
 * Response and resolution targets, measured from ticket creation. Order and payment issues are
 * urgent.
 */
record SupportSla(Duration firstResponse, Duration resolution) {

  static final SupportSla URGENT = new SupportSla(Duration.ofHours(4), Duration.ofHours(72));
  static final SupportSla STANDARD = new SupportSla(Duration.ofHours(24), Duration.ofHours(120));

  static SupportSla forCategory(SupportCategory category) {
    return switch (category) {
      case ORDER, DELIVERY, RETURN_EXCHANGE, PAYMENT, SELLER_NO_RESPONSE -> URGENT;
      case PRODUCT, ACCOUNT, OTHER -> STANDARD;
    };
  }

  Instant firstResponseDue(Instant createdAt) {
    return createdAt.plus(firstResponse);
  }

  Instant resolutionDue(Instant createdAt) {
    return createdAt.plus(resolution);
  }
}
