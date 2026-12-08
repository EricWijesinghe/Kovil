package com.kovil.promo.internal;

import com.kovil.promo.api.PromoApi.Best;
import com.kovil.promo.api.PromoApi.Line;
import com.kovil.shared.web.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Picks the largest-discount coupon combination. Pure: the caller passes the usable coupons. */
final class CouponPicker {

  private CouponPicker() {}

  /**
   * Tries every pairing of at most one platform and one seller coupon and keeps the largest total.
   * A tie keeps the earlier pairing, so the empty choice and singles win over larger combinations.
   */
  static Best best(List<CouponRow> usable, List<Line> lines) {
    List<List<CouponRow>> platform = options(funded(usable, true));
    List<List<CouponRow>> seller = options(funded(usable, false));
    Best best = new Best(List.of(), 0L);
    for (List<CouponRow> p : platform) {
      for (List<CouponRow> s : seller) {
        List<CouponRow> combo = new ArrayList<>(p);
        combo.addAll(s);
        Best candidate = score(combo, lines);
        if (!combo.isEmpty() && candidate != null && candidate.discountKrw() > best.discountKrw()) {
          best = candidate;
        }
      }
    }
    return best;
  }

  private static List<CouponRow> funded(List<CouponRow> usable, boolean platformFunded) {
    return usable.stream().filter(c -> c.platformFunded() == platformFunded).toList();
  }

  /** The empty choice first, then each coupon on its own. */
  private static List<List<CouponRow>> options(List<CouponRow> coupons) {
    List<List<CouponRow>> out = new ArrayList<>();
    out.add(List.of());
    coupons.forEach(c -> out.add(List.of(c)));
    return out;
  }

  /** Null when the combination does not apply to the cart; the discount calculator decides. */
  private static Best score(List<CouponRow> combo, List<Line> lines) {
    try {
      Map<UUID, Long> amounts = DiscountCalculator.discounts(combo, lines);
      long total = amounts.values().stream().mapToLong(Long::longValue).sum();
      return new Best(List.copyOf(amounts.keySet()), total);
    } catch (ApiException notApplicable) {
      return null;
    }
  }
}
