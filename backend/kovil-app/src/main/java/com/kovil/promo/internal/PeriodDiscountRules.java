package com.kovil.promo.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import org.springframework.http.HttpStatus;

/**
 * Pure rules for seller period discounts: input window, price math, and which transition is due.
 */
final class PeriodDiscountRules {

  static final int MIN_PERCENT = 1;
  static final int MAX_PERCENT = 90;

  private PeriodDiscountRules() {}

  static void validate(int percent, Instant startsAt, Instant endsAt, Instant now) {
    if (percent < MIN_PERCENT || percent > MAX_PERCENT) {
      throw invalid("percent must be between 1 and 90");
    }
    if (startsAt == null || endsAt == null || !endsAt.isAfter(startsAt)) {
      throw invalid("endsAt must be after startsAt");
    }
    if (!endsAt.isAfter(now)) {
      throw invalid("endsAt must be in the future");
    }
  }

  /**
   * Discounted selling price. Reuses the shared percent math; the price never drops below 1 KRW.
   */
  static long discountedPrice(long prePriceKrw, int percent) {
    return prePriceKrw - DiscountCalculator.percentOff(prePriceKrw, percent);
  }

  static boolean endsBy(PeriodDiscount discount, Instant now) {
    return !discount.endsAt().isAfter(now);
  }

  static boolean startsBy(PeriodDiscount discount, Instant now) {
    return !discount.startsAt().isAfter(now);
  }

  static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }
}
