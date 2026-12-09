package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.promo.api.PromoApi;
import com.kovil.system.BenefitKeys;
import com.kovil.system.SettingsService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class PromoServicePolicyTest {

  private static final long BUYER = 3L;
  private static final Instant NOW = Instant.parse("2026-06-01T00:00:00Z");

  private final PromoRepository repo = mock(PromoRepository.class);
  private final SettingsService settings = mock(SettingsService.class);
  private final PromoService service =
      new PromoService(
          repo, mock(ApplicationEventPublisher.class), Clock.fixed(NOW, ZoneOffset.UTC), settings);

  @Test
  void firstPurchaseTermsComeFromThePolicySettings() {
    policy(10L, 8_000L, 20_000L);

    PromoApi.Best best = service.bestCombination(BUYER, List.of(new PromoApi.Line(7L, 50_000L)));

    assertThat(best.discountKrw()).isEqualTo(5_000L);
    assertThat(best.couponIds()).containsExactly(PromoApi.FIRST_PURCHASE_COUPON_ID);
  }

  @Test
  void policyMinimumOrderIsEnforced() {
    policy(10L, 8_000L, 60_000L);

    PromoApi.Best best = service.bestCombination(BUYER, List.of(new PromoApi.Line(7L, 50_000L)));

    assertThat(best.couponIds()).isEmpty();
    assertThat(best.discountKrw()).isZero();
  }

  private void policy(long rate, long max, long min) {
    when(settings.resolveLong(BenefitKeys.FIRST_PURCHASE_RATE)).thenReturn(rate);
    when(settings.resolveLong(BenefitKeys.FIRST_PURCHASE_MAX)).thenReturn(max);
    when(settings.resolveLong(BenefitKeys.FIRST_PURCHASE_MIN)).thenReturn(min);
    when(repo.walletCoupons(eq(BUYER), anyInt())).thenReturn(List.of(firstPurchase()));
  }

  /** The seeded row: 5% capped at 5,000 with a 30,000 minimum, which the policy overrides. */
  private static CouponRow firstPurchase() {
    return new CouponRow(
        PromoApi.FIRST_PURCHASE_COUPON_ID,
        "First purchase",
        "PLATFORM",
        null,
        "PERCENT",
        null,
        5,
        5_000L,
        30_000L,
        Instant.parse("2026-01-01T00:00:00Z"),
        Instant.parse("2030-12-31T23:59:59Z"),
        1,
        null,
        0,
        "ACTIVE",
        "CLAIM",
        true,
        false,
        List.of());
  }
}
