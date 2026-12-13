package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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
      new PromoService(
          repo,
          events,
          Clock.fixed(NOW, ZoneOffset.UTC),
          mock(SettingsService.class),
          new SellerCouponsFlag(() -> true));
  private final PromoService mvp =
      new PromoService(
          repo,
          events,
          Clock.fixed(NOW, ZoneOffset.UTC),
          mock(SettingsService.class),
          new SellerCouponsFlag(() -> false));

  @Test
  void mvpRefusesSellerCouponsAtCheckout() {
    CouponRow held = sellerCoupon(true);
    when(repo.walletCouponsFor(eq(BUYER), anyList(), eq(false))).thenReturn(List.of(held));

    assertThatThrownBy(
            () -> mvp.preview(BUYER, List.of(held.id()), List.of(new Line(SELLER, 20_000L))))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void mvpHidesSellerCouponsFromStoreWalletAndClaims() {
    CouponRow open = sellerCoupon(true);
    when(repo.findById(open.id())).thenReturn(Optional.of(open));
    when(repo.walletCoupons(eq(BUYER), anyInt())).thenReturn(List.of(open));

    assertThat(mvp.storeCoupons(SELLER)).isEmpty();
    assertThat(mvp.wallet(BUYER)).isEmpty();
    assertThatThrownBy(() -> mvp.claimById(BUYER, open.id())).isInstanceOf(ApiException.class);
    mvp.issueFollowCoupons(BUYER, SELLER);
    verify(repo, never()).insertWallet(any(), anyLong());
    verify(repo, never()).liveForSeller(anyLong(), any());
  }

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
  void ordinaryReleaseReleasesRedemptions() {
    UUID order = UUID.randomUUID();

    service.release(order);

    verify(repo).releaseRedemptions(order, NOW);
  }
}
