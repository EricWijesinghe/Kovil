package com.kovil.promo.internal;

import com.kovil.promo.api.PromoDtos.CreateCouponRequest;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/** A validated coupon definition with defaults applied. Built only through {@link #of}. */
record CouponSpec(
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
    String issuanceMode,
    List<UUID> targetProductIds,
    boolean needsReview,
    String audience) {

  private static final int MAX_NAME = 120;
  private static final int MAX_PERCENT = 100;
  private static final int DEFAULT_PER_USER = 1;

  /** Percent coupons above this rate are flagged for admin review. */
  static final int REVIEW_PERCENT = 70;

  private static final String DEFAULT_MODE = "CLAIM";

  /** 대상: 전체 회원, 설문 완료 회원, or one seller's products (KOVIL-funded either way). */
  static final List<String> AUDIENCES = List.of("ALL", "SURVEY_COMPLETE", "SELLER");

  static CouponSpec of(CreateCouponRequest r) {
    require(
        r.name() != null && !r.name().isBlank() && r.name().length() <= MAX_NAME,
        "name is required (max 120)");
    require(r.startsAt() != null && r.endsAt() != null, "startsAt and endsAt are required");
    require(r.endsAt().isAfter(r.startsAt()), "endsAt must be after startsAt");
    CouponSpec spec =
        new CouponSpec(
            r.name().trim(),
            r.funding(),
            r.sellerUserId(),
            r.kind(),
            r.valueKrw(),
            r.percent(),
            r.capKrw(),
            r.minSpendKrw() == null ? 0L : r.minSpendKrw(),
            r.startsAt(),
            r.endsAt(),
            r.perUserLimit() == null ? DEFAULT_PER_USER : r.perUserLimit(),
            r.totalQuota(),
            r.issuanceMode() == null ? DEFAULT_MODE : r.issuanceMode(),
            r.targetProductIds() == null ? List.of() : List.copyOf(r.targetProductIds()),
            "PERCENT".equals(r.kind()) && r.percent() != null && r.percent() > REVIEW_PERCENT,
            r.audience() == null ? "ALL" : r.audience());
    require(AUDIENCES.contains(spec.audience), "audience must be ALL, SURVEY_COMPLETE or SELLER");
    spec.checkFunding();
    spec.checkDiscount();
    require(
        List.of("CLAIM", "FOLLOW", "DISTRIBUTION").contains(spec.issuanceMode),
        "issuanceMode must be CLAIM, FOLLOW or DISTRIBUTION");
    require(spec.minSpendKrw >= 0, "minSpendKrw must be >= 0");
    require(spec.perUserLimit > 0, "perUserLimit must be >= 1");
    require(spec.totalQuota == null || spec.totalQuota > 0, "totalQuota must be >= 1");
    return spec;
  }

  private void checkFunding() {
    require(
        "PLATFORM".equals(funding) || "SELLER".equals(funding),
        "funding must be PLATFORM or SELLER");
    boolean seller = "SELLER".equals(funding) || "SELLER".equals(audience);
    require(
        seller == (sellerUserId != null),
        "sellerUserId is required for SELLER funding or the SELLER audience only");
  }

  private void checkDiscount() {
    if ("FIXED".equals(kind)) {
      require(valueKrw != null && valueKrw > 0 && percent == null, "FIXED needs valueKrw > 0");
      require(capKrw == null, "capKrw applies to PERCENT only");
    } else if ("PERCENT".equals(kind)) {
      require(
          percent != null && percent >= 1 && percent <= MAX_PERCENT && valueKrw == null,
          "PERCENT needs percent 1..100");
      require(capKrw == null || capKrw > 0, "capKrw must be > 0");
    } else {
      require(false, "kind must be FIXED or PERCENT");
    }
  }

  private static void require(boolean ok, String message) {
    if (!ok) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, message);
    }
  }
}
