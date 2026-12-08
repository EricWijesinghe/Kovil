package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.promo.api.PromoDtos.CreateCouponRequest;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CouponSpecTest {

  private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");
  private static final Instant END = Instant.parse("2026-12-31T00:00:00Z");

  @Test
  void appliesDefaultsForMinSpendAndPerUserLimit() {
    CouponSpec spec = CouponSpec.of(request("PLATFORM", null, "FIXED", 3_000L, null, null, null));

    assertThat(spec.minSpendKrw()).isZero();
    assertThat(spec.perUserLimit()).isEqualTo(1);
  }

  @Test
  void sellerFundingNeedsSellerId() {
    assertInvalid(request("SELLER", null, "FIXED", 3_000L, null, null, null));
    assertInvalid(request("PLATFORM", 7L, "FIXED", 3_000L, null, null, null));
  }

  @Test
  void percentMustBeInRangeAndFixedNeedsValue() {
    assertInvalid(request("PLATFORM", null, "PERCENT", null, 0, null, null));
    assertInvalid(request("PLATFORM", null, "PERCENT", null, 101, null, null));
    assertInvalid(request("PLATFORM", null, "FIXED", null, null, null, null));
  }

  @Test
  void endMustBeAfterStart() {
    CreateCouponRequest bad =
        new CreateCouponRequest(
            "n",
            null,
            "PLATFORM",
            null,
            "FIXED",
            1_000L,
            null,
            null,
            null,
            END,
            START,
            null,
            null,
            null,
            null);
    assertInvalid(bad);
  }

  @Test
  void percentAboveSeventyIsFlaggedForReview() {
    CouponSpec spec = CouponSpec.of(request("PLATFORM", null, "PERCENT", null, 71, null, null));

    assertThat(spec.needsReview()).isTrue();
  }

  @Test
  void percentAtSeventyIsNotFlagged() {
    CouponSpec spec = CouponSpec.of(request("PLATFORM", null, "PERCENT", null, 70, null, null));

    assertThat(spec.needsReview()).isFalse();
  }

  @Test
  void unknownIssuanceModeIsRejected() {
    CreateCouponRequest bad =
        new CreateCouponRequest(
            "n",
            null,
            "PLATFORM",
            null,
            "FIXED",
            1_000L,
            null,
            null,
            null,
            START,
            END,
            null,
            null,
            "AUCTION",
            null);
    assertInvalid(bad);
  }

  private static void assertInvalid(CreateCouponRequest r) {
    assertThatThrownBy(() -> CouponSpec.of(r)).isInstanceOf(ApiException.class);
  }

  private static CreateCouponRequest request(
      String funding, Long seller, String kind, Long value, Integer pct, Long cap, Long min) {
    return new CreateCouponRequest(
        "summer", null, funding, seller, kind, value, pct, cap, min, START, END, null, null, null,
        null);
  }
}
