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
      String issuanceMode,
      boolean issuanceOpen,
      boolean needsReview,
      List<UUID> targetProductIds,
      String audience,
      long issuedCount,
      long costKrw) {}

  /** A seller coupon shown on the store page: what a buyer can claim, follow or receive. */
  public record StoreCoupon(
      UUID id,
      String name,
      String kind,
      Long valueKrw,
      Integer percent,
      Long capKrw,
      long minSpendKrw,
      Instant endsAt,
      String issuanceMode) {}

  /**
   * Seller coupon review queue. {@code highlight} is set when seller-funded coupons exceed {@code
   * thresholdPct} of active coupons.
   */
  public record SellerReview(
      List<CouponView> coupons,
      long activeCount,
      long activeSellerCount,
      int sellerSharePct,
      int thresholdPct,
      boolean highlight) {}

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
      String issuanceMode,
      List<UUID> targetProductIds,
      String audience) {

    /** Pre-audience shape: audience defaults to ALL (전체 회원). */
    public CreateCouponRequest(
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
        String issuanceMode,
        List<UUID> targetProductIds) {
      this(
          name,
          code,
          funding,
          sellerUserId,
          kind,
          valueKrw,
          percent,
          capKrw,
          minSpendKrw,
          startsAt,
          endsAt,
          perUserLimit,
          totalQuota,
          issuanceMode,
          targetProductIds,
          null);
    }
  }

  public record ClaimRequest(String code) {}

  public record IssueRequest(List<Long> userIds) {}

  public record IssueResult(int issued) {}

  public record StatusRequest(String status) {}
}
