package com.kovil.promo.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response bodies for the coupon endpoints. Money is whole KRW. */
public final class PromoDtos {

  private PromoDtos() {}

  /** A coupon in the buyer's wallet. Quota counters are staff-only and not exposed here. */
  public record WalletCoupon(
      UUID id,
      String name,
      String funding,
      String kind,
      Long valueKrw,
      Integer percent,
      Long capKrw,
      long minSpendKrw,
      Instant endsAt,
      String status) {}

  /** Staff view of a coupon definition. */
  public record CouponView(
      UUID id,
      String name,
      String funding,
      Long sellerUserId,
      String kind,
      Long valueKrw,
      Integer percent,
      Long capKrw,
      long minSpendKrw,
      Instant startsAt,
      Instant endsAt,
      int perUserLimit,
      Integer totalQuota,
      int redeemedCount,
      String status,
      String issuance) {}

  /** Seller center list row: the coupon plus its issuance and usage counters. */
  public record SellerCouponView(
      CouponView coupon, long issued, long used, long totalDiscountKrw, long orderSalesKrw) {}

  /** Seller-facing create body. Funding and seller come from the signed-in seller. */
  public record SellerCouponRequest(
      String name,
      String kind,
      Long valueKrw,
      Integer percent,
      Long capKrw,
      Long minSpendKrw,
      Instant startsAt,
      Instant endsAt,
      Integer totalQuota,
      String issuance) {}

  /** Returned once on create: the plain code is never stored, only its hash. */
  public record CreatedCoupon(CouponView coupon, String code) {}

  public record CreateCouponRequest(
      String name,
      String code,
      String funding,
      Long sellerUserId,
      String kind,
      Long valueKrw,
      Integer percent,
      Long capKrw,
      Long minSpendKrw,
      Instant startsAt,
      Instant endsAt,
      Integer perUserLimit,
      Integer totalQuota,
      String issuance) {}

  public record ClaimRequest(String code) {}

  public record IssueRequest(List<Long> userIds) {}

  public record IssueResult(int issued) {}

  public record StatusRequest(String status) {}
}
