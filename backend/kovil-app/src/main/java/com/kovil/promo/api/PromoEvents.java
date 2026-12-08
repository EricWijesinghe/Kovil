package com.kovil.promo.api;

import java.util.UUID;

/** Published after the wallet row commits. */
public final class PromoEvents {

  private PromoEvents() {}

  public record CouponIssued(UUID couponId, long userId) {}

  /** A wallet coupon passed its end date. Push senders listen; promo itself sends nothing. */
  public record CouponExpired(UUID couponId, long userId) {}
}
