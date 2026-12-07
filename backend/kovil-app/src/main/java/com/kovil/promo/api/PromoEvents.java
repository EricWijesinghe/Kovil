package com.kovil.promo.api;

import java.util.UUID;

/** Published after the wallet row commits. */
public final class PromoEvents {

  private PromoEvents() {}

  public record CouponIssued(UUID couponId, long userId) {}
}
