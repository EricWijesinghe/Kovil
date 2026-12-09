package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.system.SettingsService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Sold-out releases give coupons back with the 7-day grace; ordinary cancels leave end dates alone.
 */
class PromoSoldOutReleaseTest {

  private static final Instant NOW = Instant.parse("2026-12-09T03:00:00Z");
  private final PromoRepository repo = mock(PromoRepository.class);
  private final PromoService service =
      new PromoService(
          repo,
          mock(ApplicationEventPublisher.class),
          Clock.fixed(NOW, ZoneOffset.UTC),
          mock(SettingsService.class));

  @Test
  void soldOutExtendsRestoredCouponsByGracePeriod() {
    UUID order = UUID.randomUUID();

    service.releaseForSoldOut(order);

    verify(repo).releaseRedemptions(eq(order), eq(NOW), eq(PromoService.SOLD_OUT_EXTENSION_DAYS));
    assertThat(PromoService.SOLD_OUT_EXTENSION_DAYS).isEqualTo(7);
  }

  @Test
  void ordinaryReleaseDoesNotExtend() {
    UUID order = UUID.randomUUID();

    service.release(order);

    verify(repo).releaseRedemptions(eq(order), any(), eq(0));
  }
}
