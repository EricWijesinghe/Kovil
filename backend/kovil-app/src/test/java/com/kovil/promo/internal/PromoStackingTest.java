package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.promo.api.PromoApi.Line;
import com.kovil.shared.web.ApiException;
import com.kovil.system.SettingsService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class PromoStackingTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final List<Line> LINES = List.of(new Line(7L, 100_000L));

  private PromoRepository repo;
  private SettingsService settings;
  private PromoService service;

  @BeforeEach
  void setUp() {
    repo = mock(PromoRepository.class);
    settings = mock(SettingsService.class);
    service =
        new PromoService(
            repo,
            mock(ApplicationEventPublisher.class),
            Clock.fixed(NOW, ZoneOffset.UTC),
            settings,
            new SellerCouponsFlag(() -> true));
  }

  @Test
  void onePerFundingRejectsTwoPlatformCoupons() {
    givenTwoPlatformCoupons("ONE_PER_FUNDING");

    assertThatThrownBy(() -> service.preview(5L, ids(), LINES))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo("COUPON_NOT_APPLICABLE"));
  }

  @Test
  void allowDuplicatesToggleAcceptsTwoPlatformCoupons() {
    givenTwoPlatformCoupons("ALLOW_DUPLICATES");

    assertThat(service.preview(5L, ids(), LINES)).isEqualTo(2_000L);
  }

  @Test
  void requireStackingRejectsTwoSellerCouponsUnlessDuplicatesAllowed() {
    CouponRow sellerA = row("SELLER");
    CouponRow sellerB = row("SELLER");

    assertThatThrownBy(() -> PromoService.requireStacking(List.of(sellerA, sellerB), false))
        .isInstanceOf(ApiException.class);
    PromoService.requireStacking(List.of(sellerA, sellerB), true);
  }

  private void givenTwoPlatformCoupons(String mode) {
    CouponRow a = row("PLATFORM");
    CouponRow b = row("PLATFORM");
    when(settings.resolveText(eq(PromoService.STACKING_SETTING))).thenReturn(mode);
    when(repo.walletCouponsFor(anyLong(), anyList(), eq(false))).thenReturn(List.of(a, b));
    when(repo.usageCount(any(), anyLong())).thenReturn(0L);
  }

  private List<UUID> ids() {
    return List.of(UUID.randomUUID(), UUID.randomUUID());
  }

  private static CouponRow row(String funding) {
    return new CouponRow(
        UUID.randomUUID(),
        "Coupon",
        funding,
        "SELLER".equals(funding) ? 7L : null,
        "FIXED",
        1_000L,
        null,
        null,
        0L,
        NOW.minusSeconds(60),
        NOW.plusSeconds(3_600),
        1,
        null,
        0,
        "ACTIVE",
        "DOWNLOAD",
        true,
        false,
        List.of());
  }
}
