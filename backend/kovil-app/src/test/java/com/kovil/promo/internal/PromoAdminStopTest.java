package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.promo.api.PromoDtos.SellerReview;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class PromoAdminStopTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final Actor STAFF = new Actor(1L, Set.of());

  private PromoRepository repo;
  private AuditWriter audit;
  private PromoAdminService service;

  @BeforeEach
  void setUp() {
    repo = mock(PromoRepository.class);
    audit = mock(AuditWriter.class);
    service =
        new PromoAdminService(
            repo, mock(ApplicationEventPublisher.class), audit, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void stopMovesSellerCouponToStoppedAndAudits() {
    UUID id = UUID.randomUUID();
    CouponRow seller = coupon(id, "SELLER", "ACTIVE");
    CouponRow stopped = coupon(id, "SELLER", "STOPPED");
    when(repo.findById(id)).thenReturn(Optional.of(seller)).thenReturn(Optional.of(stopped));

    var view = service.stop(STAFF, id);

    verify(repo).setStatus(id, "STOPPED");
    verify(audit).append(any());
    assertThat(view.status()).isEqualTo("STOPPED");
  }

  @Test
  void stopRefusesPlatformCouponAndNeverWrites() {
    UUID id = UUID.randomUUID();
    when(repo.findById(id)).thenReturn(Optional.of(coupon(id, "PLATFORM", "ACTIVE")));

    assertThatThrownBy(() -> service.stop(STAFF, id))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.status()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
    verify(repo, never()).setStatus(any(), anyString());
  }

  @Test
  void stoppedCouponCannotBeResumed() {
    UUID id = UUID.randomUUID();
    when(repo.findById(id)).thenReturn(Optional.of(coupon(id, "SELLER", "STOPPED")));

    assertThatThrownBy(() -> service.setStatus(STAFF, id, "ACTIVE"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT));
    verify(repo, never()).setStatus(eq(id), anyString());
  }

  @Test
  void sellerReviewHighlightsAboveSeventyPercent() {
    when(repo.activeCounts()).thenReturn(new long[] {10, 8});
    when(repo.listSellerFunded(PromoAdminService.LIST_LIMIT)).thenReturn(java.util.List.of());

    SellerReview review = service.sellerReview();

    assertThat(review.sellerSharePct()).isEqualTo(80);
    assertThat(review.highlight()).isTrue();
    assertThat(review.thresholdPct()).isEqualTo(70);
  }

  @Test
  void sellerReviewStaysQuietAtExactlySeventyPercent() {
    when(repo.activeCounts()).thenReturn(new long[] {10, 7});
    when(repo.listSellerFunded(PromoAdminService.LIST_LIMIT)).thenReturn(java.util.List.of());

    assertThat(service.sellerReview().highlight()).isFalse();
  }

  private static CouponRow coupon(UUID id, String funding, String status) {
    return new CouponRow(
        id,
        "Spring",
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
        status,
        "DOWNLOAD",
        true,
        false,
        List.of());
  }
}
