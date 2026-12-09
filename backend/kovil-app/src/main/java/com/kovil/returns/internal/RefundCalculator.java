package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnReason;
import java.util.ArrayList;
import java.util.List;

/**
 * ADR-MRP-1 rev.1 coupon recovery, as pure math. The quote endpoint and the refund both call {@link
 * #step}, so the breakdown a buyer sees is the amount that is refunded.
 *
 * <p>Cumulative form: R is the eligible subtotal returned so far on the order (earlier completed
 * returns plus this one), S the coupon's eligible subtotal at checkout, D its discount. While S - R
 * stays at or above the minimum spend the coupon keeps D * R / S (floored); otherwise the whole D
 * is withdrawn. A return's refund is the change in the cumulative refund, so repeated partial
 * returns sum to the cumulative target and never double-count.
 */
final class RefundCalculator {

  private RefundCalculator() {}

  /** One coupon on the order. eligibleKrw is S; platformFunded ignores sellerId. */
  record Coupon(
      String couponId,
      boolean platformFunded,
      long sellerId,
      long minSpendKrw,
      long discountKrw,
      long eligibleKrw) {}

  /** A returned order line's gross (unit price times returned qty). */
  record Returned(long sellerId, long grossKrw) {}

  /** Per-coupon change caused by this return. withdrawn is true when the discount was pulled. */
  record CouponStep(
      String couponId, boolean platformFunded, long recoveredKrw, boolean withdrawn) {}

  /**
   * One return's money. refundKrw is cash back to the buyer; recoveryKrw = grossKrw - refundKrw is
   * the discount the buyer no longer earns, split into the seller-funded and platform-funded parts.
   */
  record Step(
      long grossKrw,
      long refundKrw,
      long recoveryKrw,
      long sellerRecoveryKrw,
      long platformRecoveryKrw,
      long absorbedKrw,
      List<CouponStep> coupons) {}

  /**
   * Computes the step for returning {@code requested} on top of {@code prior}, for the seller order
   * of {@code sellerId}. A later return that would need a clawback refunds 0 and the difference
   * stays with the platform (shortcut: no clawback flow, owner decision).
   */
  static Step step(
      List<Coupon> coupons, List<Returned> prior, List<Returned> requested, long sellerId) {
    List<Returned> after = new ArrayList<>(prior);
    after.addAll(requested);
    long before = cumulativeRefund(coupons, prior);
    long gross = grossOf(requested);
    long refund = Math.max(0L, cumulativeRefund(coupons, after) - before);
    long recovery = gross - refund;
    long sellerDelta = 0L;
    long totalDelta = 0L;
    List<CouponStep> steps = new ArrayList<>();
    for (Coupon coupon : coupons) {
      long delta = deduction(coupon, after) - deduction(coupon, prior);
      steps.add(
          new CouponStep(
              coupon.couponId(), coupon.platformFunded(), delta, withdrawn(coupon, after)));
      totalDelta += delta;
      if (!coupon.platformFunded() && coupon.sellerId() == sellerId) {
        sellerDelta += delta;
      }
    }
    long sellerRecovery = Math.min(recovery, sellerDelta);
    // Clawback the buyer could not be charged for: KOVIL absorbs it (ADR-MRP-1 rev.1).
    long absorbed = Math.max(0L, totalDelta - recovery);
    return new Step(
        gross,
        refund,
        recovery,
        sellerRecovery,
        recovery - sellerRecovery,
        absorbed,
        List.copyOf(steps));
  }

  /** Round-trip return shipping the buyer pays when the reason is buyer-paid (proto c-claim-3). */
  static final long RETURN_SHIPPING_FEE_KRW = 6_000L;

  /**
   * Shipping the buyer bears for a return. Size fit and change of mind (청약철회) are the buyer's
   * choice, so the buyer pays the round-trip fee; seller-fault reasons bear none. Null reason:
   * none.
   */
  static long buyerShippingKrw(ReturnReason reason, long shippingFeeKrw) {
    if (reason == ReturnReason.CHANGED_MIND || reason == ReturnReason.SIZE_MISMATCH) {
      return shippingFeeKrw;
    }
    return 0L;
  }

  /** Cash refunded after the buyer's return shipping is deducted; never below zero. */
  static long refundAfterShipping(long refundKrw, ReturnReason reason) {
    return Math.max(0L, refundKrw - buyerShippingKrw(reason, RETURN_SHIPPING_FEE_KRW));
  }

  /** Cumulative cash the buyer keeps back for the given returned set, never below zero. */
  static long cumulativeRefund(List<Coupon> coupons, List<Returned> returned) {
    long owed = grossOf(returned);
    for (Coupon coupon : coupons) {
      owed -= deduction(coupon, returned);
    }
    return Math.max(0L, owed);
  }

  /** The coupon's discount still earned on the returned set. */
  static long deduction(Coupon coupon, List<Returned> returned) {
    long returnedEligible = eligibleReturned(coupon, returned);
    if (returnedEligible == 0L) {
      return 0L;
    }
    long remaining = coupon.eligibleKrw() - returnedEligible;
    if (remaining >= coupon.minSpendKrw()) {
      return Math.multiplyExact(coupon.discountKrw(), returnedEligible) / coupon.eligibleKrw();
    }
    return coupon.discountKrw();
  }

  private static boolean withdrawn(Coupon coupon, List<Returned> returned) {
    long returnedEligible = eligibleReturned(coupon, returned);
    return returnedEligible > 0L && coupon.eligibleKrw() - returnedEligible < coupon.minSpendKrw();
  }

  private static long eligibleReturned(Coupon coupon, List<Returned> returned) {
    long sum = 0L;
    for (Returned line : returned) {
      if (coupon.platformFunded() || line.sellerId() == coupon.sellerId()) {
        sum += line.grossKrw();
      }
    }
    return sum;
  }

  private static long grossOf(List<Returned> lines) {
    long sum = 0L;
    for (Returned line : lines) {
      sum += line.grossKrw();
    }
    return sum;
  }
}
