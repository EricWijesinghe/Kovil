package com.kovil.promo.internal;

import static java.util.Comparator.comparing;

import com.kovil.promo.api.PromoApi.Line;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/**
 * Pure discount math. Platform coupons apply first, then seller coupons; each discount is clipped
 * to what is left of the items total, so the order total never goes negative.
 */
final class DiscountCalculator {

  private static final long PERCENT_BASE = 100L;

  private DiscountCalculator() {}

  /** Coupon id to KRW discount, in application order. Throws 422 when a coupon does not apply. */
  static Map<UUID, Long> discounts(List<CouponRow> coupons, List<Line> lines) {
    long remaining = lines.stream().mapToLong(Line::lineTotalKrw).sum();
    Map<UUID, Long> out = new LinkedHashMap<>();
    List<CouponRow> ordered = new ArrayList<>(coupons);
    ordered.sort(comparing((CouponRow c) -> !c.platformFunded()));
    for (CouponRow coupon : ordered) {
      long amount = Math.min(rawDiscount(coupon, eligibleSubtotal(coupon, lines)), remaining);
      if (amount <= 0) {
        throw notApplicable("A coupon does not apply to these items");
      }
      remaining -= amount;
      out.put(coupon.id(), amount);
    }
    return out;
  }

  private static long eligibleSubtotal(CouponRow coupon, List<Line> lines) {
    long sum = 0;
    for (Line line : lines) {
      if (covers(coupon, line)) {
        sum += line.lineTotalKrw();
      }
    }
    if (sum < coupon.minSpendKrw()) {
      throw notApplicable("Minimum spend for this coupon is not met");
    }
    return sum;
  }

  /**
   * A coupon tied to a seller (seller-funded, or KOVIL-funded with the SELLER audience) covers that
   * seller's lines only, narrowed to its targets when it has any.
   */
  private static boolean covers(CouponRow coupon, Line line) {
    if (coupon.sellerUserId() != null && line.sellerUserId() != coupon.sellerUserId()) {
      return false;
    }
    return coupon.targetProductIds().isEmpty()
        || coupon.targetProductIds().contains(line.productPublicId());
  }

  private static long rawDiscount(CouponRow coupon, long eligible) {
    if ("FIXED".equals(coupon.kind())) {
      return Math.min(coupon.valueKrw(), eligible);
    }
    long percentOff = percentOff(eligible, coupon.percent());
    return coupon.capKrw() == null ? percentOff : Math.min(percentOff, coupon.capKrw());
  }

  /** Whole KRW off {@code base} at {@code percent}, rounded down. Shared with period discounts. */
  static long percentOff(long base, long percent) {
    return base * percent / PERCENT_BASE;
  }

  static ApiException notApplicable(String detail) {
    return new ApiException(
        HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.COUPON_NOT_APPLICABLE, detail);
  }
}
