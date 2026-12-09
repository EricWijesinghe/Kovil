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

import com.kovil.catalog.api.ProductPricingApi;
import com.kovil.catalog.api.ProductPricingApi.ProductPrice;
import com.kovil.promo.api.PeriodDiscountDtos.CreateRequest;
import com.kovil.promo.api.PeriodDiscountDtos.View;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PeriodDiscountServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final long SELLER = 7L;
  private static final long PRE = 10_000L;

  private PeriodDiscountRepository repo;
  private ProductPricingApi pricing;
  private PeriodDiscountService service;
  private UUID product;

  @BeforeEach
  void setUp() {
    repo = mock(PeriodDiscountRepository.class);
    pricing = mock(ProductPricingApi.class);
    service = new PeriodDiscountService(repo, pricing, Clock.fixed(NOW, ZoneOffset.UTC));
    product = UUID.randomUUID();
    when(pricing.priceOf(anyLong(), any())).thenReturn(new ProductPrice(PRE, null));
  }

  @Test
  void createInsertsScheduledWithPreDiscountPriceAndDoesNotWriteBeforeStart() {
    // Arrange
    CreateRequest request = new CreateRequest(30, NOW.plusSeconds(600), NOW.plusSeconds(7200));

    // Act
    View view = service.create(SELLER, product, request);

    // Assert
    assertThat(view.status()).isEqualTo(PeriodDiscount.SCHEDULED);
    assertThat(view.prePriceKrw()).isEqualTo(PRE);
    assertThat(view.discountedPriceKrw()).isEqualTo(7_000L);
    verify(repo).insert(any());
    verify(pricing).setPriceLocked(product, true);
    verify(pricing, never()).applyPrice(any(), anyLong(), any());
  }

  @Test
  void createAppliesImmediatelyWhenWindowAlreadyOpen() {
    CreateRequest request = new CreateRequest(20, NOW, NOW.plusSeconds(7200));

    View view = service.create(SELLER, product, request);

    assertThat(view.status()).isEqualTo(PeriodDiscount.ACTIVE);
    verify(pricing).applyPrice(product, 8_000L, PRE);
    verify(repo).setStatus(eq(view.id()), eq(PeriodDiscount.ACTIVE));
  }

  @Test
  void sweepAppliesDueScheduledDiscountWithPreDiscountAsCompareAt() {
    PeriodDiscount scheduled = discount(PeriodDiscount.SCHEDULED, null, NOW, NOW.plusSeconds(60));
    when(repo.lockDue(NOW, PeriodDiscountService.SWEEP_BATCH))
        .thenReturn(java.util.List.of(scheduled));

    int touched = service.sweep(NOW);

    assertThat(touched).isEqualTo(1);
    verify(pricing).applyPrice(product, 7_000L, PRE);
    verify(repo).setStatus(scheduled.id(), PeriodDiscount.ACTIVE);
  }

  @Test
  void sweepRevertsActiveDiscountAtEndAndRestoresPriorCompareAt() {
    Instant end = NOW.minusSeconds(1);
    PeriodDiscount active = discount(PeriodDiscount.ACTIVE, 12_000L, NOW.minusSeconds(3600), end);
    when(repo.lockDue(NOW, PeriodDiscountService.SWEEP_BATCH))
        .thenReturn(java.util.List.of(active));

    service.sweep(NOW);

    verify(pricing).applyPrice(product, PRE, 12_000L);
    verify(pricing).setPriceLocked(product, false);
    verify(repo).setStatus(active.id(), PeriodDiscount.ENDED);
  }

  @Test
  void sweepEndsMissedScheduledWindowWithoutTouchingPrice() {
    PeriodDiscount missed =
        discount(PeriodDiscount.SCHEDULED, null, NOW.minusSeconds(7200), NOW.minusSeconds(60));
    when(repo.lockDue(NOW, PeriodDiscountService.SWEEP_BATCH))
        .thenReturn(java.util.List.of(missed));

    service.sweep(NOW);

    verify(pricing, never()).applyPrice(any(), anyLong(), any());
    verify(pricing).setPriceLocked(product, false);
    verify(repo).setStatus(missed.id(), PeriodDiscount.ENDED);
  }

  @Test
  void cancelRestoresActivePriceAndIgnoresClosedDiscount() {
    PeriodDiscount active =
        discount(PeriodDiscount.ACTIVE, null, NOW.minusSeconds(60), NOW.plusSeconds(60));
    when(repo.findOwned(active.id(), SELLER)).thenReturn(Optional.of(active));

    View view = service.cancel(SELLER, active.productPublicId(), active.id());

    assertThat(view.status()).isEqualTo(PeriodDiscount.CANCELLED);
    verify(pricing).applyPrice(product, PRE, null);
    verify(pricing).setPriceLocked(product, false);
  }

  @Test
  void cancelOfClosedDiscountIsNoOp() {
    PeriodDiscount ended =
        discount(PeriodDiscount.ENDED, null, NOW.minusSeconds(60), NOW.minusSeconds(1));
    when(repo.findOwned(ended.id(), SELLER)).thenReturn(Optional.of(ended));

    View view = service.cancel(SELLER, ended.productPublicId(), ended.id());

    assertThat(view.status()).isEqualTo(PeriodDiscount.ENDED);
    verify(pricing, never()).applyPrice(any(), anyLong(), any());
  }

  @Test
  void cancelRejectsDiscountOfAnotherProductInThePath() {
    PeriodDiscount active =
        discount(PeriodDiscount.ACTIVE, null, NOW.minusSeconds(60), NOW.plusSeconds(60));
    when(repo.findOwned(active.id(), SELLER)).thenReturn(Optional.of(active));

    assertThatThrownBy(() -> service.cancel(SELLER, UUID.randomUUID(), active.id()))
        .isInstanceOf(ApiException.class);
    verify(pricing, never()).applyPrice(any(), anyLong(), any());
    verify(repo, never()).setStatus(any(), any());
  }

  private PeriodDiscount discount(String status, Long prior, Instant start, Instant end) {
    return new PeriodDiscount(
        UUID.randomUUID(), product, SELLER, 30, PRE, prior, start, end, status);
  }
}
