package com.kovil.returns.api;

import java.util.List;
import java.util.UUID;

/**
 * Exact breakdown of a return refund (ADR-MRP-1 rev.1). The same computation produces the refund at
 * completion, so refundKrw here is what the buyer receives.
 */
public record ReturnQuoteView(
    UUID orderId,
    List<LineQuote> lines,
    long grossKrw,
    List<CouponQuote> coupons,
    long couponRecoveryKrw,
    long couponBenefitAdjustedKrw,
    PointsQuote points,
    long shippingKrw,
    long refundKrw,
    /** True for a virtual-account payment: the request must carry a refundAccount. */
    boolean refundAccountRequired) {

  public record LineQuote(UUID orderLineId, int qty, long unitPriceKrw, long grossKrw) {}

  /** funding is PLATFORM or SELLER; withdrawn means the discount no longer applies at all. */
  /** Seller-level split of a full cancel of the open lines (ADR-MRP-1 rev.1). */
  public record SellerSplit(
      UUID sellerOrderId,
      long grossKrw,
      long refundKrw,
      long recoveryKrw,
      long sellerRecoveryKrw) {}

  public record CouponQuote(
      String couponId, String funding, long recoveredKrw, boolean withdrawn) {}

  /** Points earned on the returned value are clawed back; points spent are restored. */
  public record PointsQuote(long earnClawbackKrw, long spendRestoreKrw) {}
}
