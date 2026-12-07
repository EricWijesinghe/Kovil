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
    PointsQuote points,
    long shippingKrw,
    long refundKrw) {

  public record LineQuote(UUID orderLineId, int qty, long unitPriceKrw, long grossKrw) {}

  /** funding is PLATFORM or SELLER; withdrawn means the discount no longer applies at all. */
  public record CouponQuote(
      String couponId, String funding, long recoveredKrw, boolean withdrawn) {}

  /** Points earned on the returned value are clawed back; points spent are restored. */
  public record PointsQuote(long earnClawbackKrw, long spendRestoreKrw) {}
}
