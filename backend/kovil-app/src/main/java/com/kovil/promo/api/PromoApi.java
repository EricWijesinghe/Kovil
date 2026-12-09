package com.kovil.promo.api;

import java.util.List;
import java.util.UUID;

/**
 * Checkout port for coupons. Order calls it inside the checkout and payment transactions, so a
 * reservation rolls back with a failed order and a commit joins the payment-confirm transaction.
 */
public interface PromoApi {

  /** Seeded by V1002__style_survey.sql: the style-survey welcome coupon. */
  UUID STYLE_SURVEY_COUPON_ID = UUID.fromString("0196f000-0000-7000-8000-00000000c013");

  /**
   * Seeded by V9992__first_purchase_coupon.sql: terms come from the benefits policy at apply time.
   */
  UUID FIRST_PURCHASE_COUPON_ID = UUID.fromString("0196f000-0000-7000-8000-00000000c014");

  /** Adds the style-survey welcome coupon to the wallet. A holder is not re-issued. */
  void issueStyleSurveyCoupon(long userId);

  /**
   * Adds the first-purchase coupon to the wallet. Idempotent; the caller checks it is a first
   * purchase.
   */
  void grantFirstPurchaseCoupon(long userId);

  /** One checkout line as promo sees it: the seller it belongs to and its pre-discount total. */
  record Line(long sellerUserId, UUID productPublicId, long lineTotalKrw) {

    /** A line with no product id: only matches coupons that do not target products. */
    public Line(long sellerUserId, long lineTotalKrw) {
      this(sellerUserId, null, lineTotalKrw);
    }
  }

  /** Adds the seller's live FOLLOW-mode coupons to the buyer's wallet, e.g. on shop follow. */
  void issueFollowCoupons(long userId, long sellerUserId);

  /**
   * Discount in whole KRW for the given wallet coupons, without reserving anything. Throws 422 when
   * a coupon is not in the buyer's wallet, not active, expired, exhausted or not applicable.
   */
  long preview(long buyerId, List<UUID> couponIds, List<Line> lines);

  /** Coupons picked for the cart and their total discount. Empty and zero when none applies. */
  record Best(List<UUID> couponIds, long discountKrw) {}

  /**
   * Largest-discount wallet combination for the cart: at most one platform and one seller coupon.
   * Reserves nothing; the chosen ids still go through {@link #preview} or {@link #reserve}.
   */
  Best bestCombination(long buyerId, List<Line> lines);

  /** Validates as {@link #preview} and reserves the redemptions for the order under row locks. */
  long reserve(UUID orderId, long buyerId, List<UUID> couponIds, List<Line> lines);

  /** Coupons the order still holds a reservation for; a resumed checkout re-validates these. */
  List<UUID> reservedCouponIds(UUID orderId);

  /** Marks the order's reserved redemptions as used. Idempotent. */
  void commit(UUID orderId);

  /**
   * Returns the order's redemptions to the coupon quota, for failure, timeout, cancel or refund.
   */
  void release(UUID orderId);

  /**
   * Sold-out cancel: extends each coupon the order used by 7 days from its current end (or from now
   * when already ended), so the restored coupon stays usable. Call before {@link #release}.
   */
  void extendForSoldOut(UUID orderId);
}
