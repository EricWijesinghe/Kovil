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

  /**
   * Discounted unit prices are floored to this step (ADR-091), so the displayed price is what is
   * charged.
   */
  static final long PRICE_STEP_KRW = 10L;

  static final long MIN_PRICE_KRW = 1L;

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
   * Discounted selling price: the pre-discount price less the shared percent math, floored to a 10
   * KRW step (ADR-091). Never below 1 KRW.
   */
  static long discountedPrice(long prePriceKrw, int percent) {
    long raw = prePriceKrw - DiscountCalculator.percentOff(prePriceKrw, percent);
    long floored = raw / PRICE_STEP_KRW * PRICE_STEP_KRW;
    return Math.max(MIN_PRICE_KRW, floored);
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
