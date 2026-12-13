package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.promo.api.PromoDtos.CreateCouponRequest;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class PromoSellerServiceTest {

  private static final long SELLER = 10L;
  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final Actor ACTOR = new Actor(SELLER, Set.of());

  private final PromoRepository repo = mock(PromoRepository.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
  private final PromoAdminService admin =
      new PromoAdminService(repo, mock(ApplicationEventPublisher.class), audit, clock);
  private final PromoSellerService sellers =
      new PromoSellerService(admin, repo, audit, new SellerCouponsFlag(() -> true));

  @Test
  void mvpRefusesEverySellerCouponAction() {
    PromoSellerService mvp =
        new PromoSellerService(admin, repo, audit, new SellerCouponsFlag(() -> false));
    UUID id = UUID.randomUUID();

    assertThatThrownBy(() -> mvp.list(SELLER)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> mvp.stop(ACTOR, id)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> mvp.distribute(ACTOR, id, List.of(1L)))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).setIssuanceOpen(any(), anyBoolean());
  }

  @Test
  void percentAboveSeventyGoesToReviewQueue() {
    UUID id = UUID.randomUUID();
    when(repo.findById(any())).thenReturn(Optional.of(row(id, 80)));

    sellers.create(ACTOR, request("PERCENT", 80, 5_000L));

    ArgumentCaptor<CouponSpec> spec = ArgumentCaptor.forClass(CouponSpec.class);
    verify(repo).insertCoupon(any(), anyString(), spec.capture(), any());
    assertThat(spec.getValue().needsReview()).isTrue();
    assertThat(spec.getValue().funding()).isEqualTo("SELLER");
    assertThat(spec.getValue().sellerUserId()).isEqualTo(SELLER);
  }

  @Test
  void sellerPercentCouponWithoutMaxDiscountIsRejected() {
    assertThatThrownBy(() -> sellers.create(ACTOR, request("PERCENT", 20, null)))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertCoupon(any(), anyString(), any(), any());
  }

  @Test
  void stopClosesIssuanceWithoutTouchingWallets() {
    UUID id = UUID.randomUUID();
    when(repo.findById(id)).thenReturn(Optional.of(row(id, 10)));

    sellers.stop(ACTOR, id);

    verify(repo).setIssuanceOpen(id, false);
    verify(repo, never()).insertWallet(any(), anyLong());
  }

  private static CreateCouponRequest request(String kind, Integer percent, Long cap) {
    return new CreateCouponRequest(
        "summer",
        null,
        null,
        null,
        kind,
        null,
        percent,
        cap,
        null,
        NOW.minusSeconds(60),
        NOW.plusSeconds(3_600),
        null,
        null,
        null,
        null);
  }

  private static CouponRow row(UUID id, int percent) {
    return new CouponRow(
        id,
        "summer",
        "SELLER",
        SELLER,
        "PERCENT",
        null,
        percent,
        5_000L,
        0L,
        NOW.minusSeconds(60),
        NOW.plusSeconds(3_600),
        1,
        null,
        0,
        "ACTIVE",
        "CLAIM",
        true,
        percent > CouponSpec.REVIEW_PERCENT,
        List.of());
  }
}
