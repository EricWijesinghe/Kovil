package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.promo.api.PromoApi;
import com.kovil.promo.api.PromoApi.Line;
import com.kovil.promo.api.PromoDtos.CreateCouponRequest;
import com.kovil.shared.web.ApiException;
import com.kovil.system.SettingsService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** Coupon 대상 (audience): 전체 회원, 설문 완료 회원, 판매자 상품 (prototype a-coupons, A-11). */
class CouponAudienceTest {

  private static final Instant NOW = Instant.parse("2026-12-14T00:00:00Z");
  private static final Instant START = NOW.minusSeconds(60);
  private static final Instant END = NOW.plusSeconds(86_400);
  private static final long BUYER = 42L;
  private static final long SELLER = 10L;

  private final PromoRepository repo = mock(PromoRepository.class);
  private final PromoService service =
      new PromoService(
          repo,
          mock(ApplicationEventPublisher.class),
          Clock.fixed(NOW, ZoneOffset.UTC),
          mock(SettingsService.class));

  @Test
  void audienceDefaultsToEveryone() {
    assertThat(CouponSpec.of(request(null, null)).audience()).isEqualTo("ALL");
  }

  @Test
  void sellerAudienceNeedsASellerAndOnlyThatAudienceMayNameOne() {
    assertThat(CouponSpec.of(request("SELLER", SELLER)).sellerUserId()).isEqualTo(SELLER);
    assertThatThrownBy(() -> CouponSpec.of(request("SELLER", null)))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> CouponSpec.of(request("ALL", SELLER)))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> CouponSpec.of(request("VIP", null))).isInstanceOf(ApiException.class);
  }

  @Test
  void sellerAudienceCouponCoversOnlyThatSellersLines() {
    CouponRow coupon = row("SELLER", SELLER);
    List<Line> lines = List.of(new Line(SELLER, 10_000L), new Line(99L, 50_000L));

    assertThat(DiscountCalculator.discounts(List.of(coupon), lines)).containsValue(1_000L);
    assertThatThrownBy(
            () -> DiscountCalculator.discounts(List.of(coupon), List.of(new Line(99L, 9_000L))))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void surveyAudienceCouponCannotBeClaimedByCode() {
    CouponRow coupon = row("SURVEY_COMPLETE", null);
    when(repo.findById(coupon.id())).thenReturn(Optional.of(coupon));

    assertThatThrownBy(() -> service.claimById(BUYER, coupon.id()))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertWallet(eq(coupon.id()), anyLong());
  }

  @Test
  void finishingTheSurveyGrantsEveryLiveSurveyAudienceCoupon() {
    CouponRow coupon = row("SURVEY_COMPLETE", null);
    when(repo.liveForAudience(eq("SURVEY_COMPLETE"), any())).thenReturn(List.of(coupon));

    service.issueStyleSurveyCoupon(BUYER);

    verify(repo).insertWallet(PromoApi.STYLE_SURVEY_COUPON_ID, BUYER);
    verify(repo).insertWallet(coupon.id(), BUYER);
  }

  private static CreateCouponRequest request(String audience, Long seller) {
    return new CreateCouponRequest(
        "설문 완료 웰컴",
        null,
        "PLATFORM",
        seller,
        "FIXED",
        1_000L,
        null,
        null,
        null,
        START,
        END,
        null,
        null,
        null,
        null,
        audience);
  }

  private static CouponRow row(String audience, Long seller) {
    return new CouponRow(
        UUID.randomUUID(),
        "c",
        "PLATFORM",
        seller,
        "FIXED",
        1_000L,
        null,
        null,
        0L,
        START,
        END,
        1,
        null,
        0,
        "ACTIVE",
        "CLAIM",
        true,
        false,
        List.of(),
        audience);
  }
}
