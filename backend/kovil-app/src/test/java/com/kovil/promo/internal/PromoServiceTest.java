package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.promo.api.PromoApi.Line;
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

class PromoServiceTest {

  private static final long BUYER = 42L;
  private static final long SELLER = 10L;
  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

  private final PromoRepository repo = mock(PromoRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final PromoService service =
      new PromoService(repo, events, Clock.fixed(NOW, ZoneOffset.UTC), mock(SettingsService.class));

  @Test
  void stoppingIssuanceDoesNotRevokeHeldCoupon() {
    CouponRow held = sellerCoupon(false);
    when(repo.walletCouponsFor(eq(BUYER), anyList(), eq(false))).thenReturn(List.of(held));
    when(repo.usageCount(held.id(), BUYER)).thenReturn(0L);

    long discount = service.preview(BUYER, List.of(held.id()), List.of(new Line(SELLER, 20_000L)));

    assertThat(discount).isEqualTo(3_000L);
  }

  @Test
  void stoppedCouponCannotBeClaimedAnymore() {
    CouponRow closed = sellerCoupon(false);
    when(repo.findById(closed.id())).thenReturn(Optional.of(closed));

    assertThatThrownBy(() -> service.claimById(BUYER, closed.id()))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertWallet(any(), anyLong());
  }

  private static CouponRow sellerCoupon(boolean issuanceOpen) {
    return new CouponRow(
        UUID.randomUUID(),
        "seller fixed",
        "SELLER",
        SELLER,
        "FIXED",
        3_000L,
        null,
        null,
        0L,
        NOW.minusSeconds(60),
        NOW.plusSeconds(3_600),
        1,
        null,
        0,
        "ACTIVE",
        "CLAIM",
        issuanceOpen,
        false,
        List.of());
  }

  @Test
  void soldOutReturnGivesEndedCouponsAWeekAndReleasesThem() {
    UUID order = UUID.randomUUID();

    service.releaseAfterSoldOut(order);

    var until = NOW.plus(java.time.Duration.ofDays(7));
    var inOrder = org.mockito.Mockito.inOrder(repo);
    inOrder.verify(repo).extendEndedForSoldOut(order, NOW, until);
    inOrder.verify(repo).releaseRedemptions(order, NOW);
  }

  @Test
  void ordinaryReleaseDoesNotExtendCoupons() {
    UUID order = UUID.randomUUID();

    service.release(order);

    verify(repo, never()).extendEndedForSoldOut(any(), any(), any());
    verify(repo).releaseRedemptions(order, NOW);
  }
}
