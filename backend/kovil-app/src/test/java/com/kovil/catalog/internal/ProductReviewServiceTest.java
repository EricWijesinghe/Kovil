package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogDtos.ApproveRequest;
import com.kovil.catalog.api.CatalogDtos.TakedownRequest;
import com.kovil.catalog.api.ProductApproved;
import com.kovil.catalog.api.ProductTakenDown;
import com.kovil.catalog.api.TakedownReason;
import com.kovil.seller.api.SellerWithdrawalApi;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ProductReviewServiceTest {

  private static final UUID PID = UUID.randomUUID();

  private final ProductRepository products = mock(ProductRepository.class);
  private final ProductViews views = mock(ProductViews.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final SellerWithdrawalApi withdrawals = mock(SellerWithdrawalApi.class);
  private final ProductReviewService service =
      new ProductReviewService(products, views, events, withdrawals);

  @Test
  void staleVersionIsRejectedBeforeAnyWrite() {
    stubRow(ProductStatus.PENDING_REVIEW, 3L);

    assertThatThrownBy(() -> service.approve(PID, 7L, new ApproveRequest("2")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("Stale");
    verify(products, never()).setStatus(anyLong(), any(), any(), any());
    verifyNoInteractions(events);
  }

  @Test
  void approvePersistsLiveAndPublishesProductApproved() {
    stubRow(ProductStatus.PENDING_REVIEW, 3L);

    service.approve(PID, 7L, new ApproveRequest("3"));

    verify(products).setStatus(1L, ProductStatus.LIVE, null, 7L);
    verify(events).publishEvent(new ProductApproved(PID, 55L));
  }

  @Test
  void approvingANonPendingProductIsIllegal() {
    stubRow(ProductStatus.DRAFT, 3L);

    assertThatThrownBy(() -> service.approve(PID, 7L, new ApproveRequest("3")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("DRAFT -> LIVE");
    verifyNoInteractions(events);
  }

  @Test
  void takedownWithoutCodedReasonIsRejectedBeforeAnyWrite() {
    stubRow(ProductStatus.LIVE, 3L);

    assertThatThrownBy(() -> service.takeDown(PID, 7L, new TakedownRequest(null, "x")))
        .isInstanceOf(ApiException.class);
    verify(products, never()).setTakedown(anyLong(), any(), any(), anyLong());
    verifyNoInteractions(events);
  }

  @Test
  void takedownReasonOtherNeedsAMemo() {
    stubRow(ProductStatus.LIVE, 3L);

    assertThatThrownBy(
            () -> service.takeDown(PID, 7L, new TakedownRequest(TakedownReason.OTHER, "  ")))
        .isInstanceOf(ApiException.class);
    verify(products, never()).setTakedown(anyLong(), any(), any(), anyLong());
  }

  @Test
  void takedownStoresCodedReasonAndMemoAndPublishesEvent() {
    stubRow(ProductStatus.LIVE, 3L);

    service.takeDown(PID, 7L, new TakedownRequest(TakedownReason.OTHER, " image is not ours "));

    verify(products).setTakedown(1L, "OTHER", "image is not ours", 7L);
    verify(events)
        .publishEvent(new ProductTakenDown(PID, 55L, "Linen shirt", TakedownReason.OTHER));
  }

  @Test
  void takedownWithoutMemoStoresNullMemo() {
    stubRow(ProductStatus.PAUSED, 3L);

    service.takeDown(PID, 7L, new TakedownRequest(TakedownReason.PRICING_ERROR, null));

    verify(products).setTakedown(1L, "PRICING_ERROR", null, 7L);
  }

  @Test
  void takedownOfADraftIsIllegal() {
    stubRow(ProductStatus.DRAFT, 3L);

    assertThatThrownBy(
            () -> service.takeDown(PID, 7L, new TakedownRequest(TakedownReason.FALSE_CLAIM, null)))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("DRAFT -> TAKEN_DOWN");
    verifyNoInteractions(events);
  }

  @Test
  void approveIsRefusedWhileTheSellerIsLeaving() {
    stubRow(ProductStatus.PENDING_REVIEW, 3L);
    when(withdrawals.hasFiledWithdrawal(55L)).thenReturn(true);

    assertThatThrownBy(() -> service.approve(PID, 7L, new ApproveRequest("3")))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.WITHDRAWAL_BLOCKED);
    verify(products, never()).setStatus(anyLong(), any(), any(), any());
  }

  void dayQueueBoundsTheSeoulDayWindowInTheDatabase() {
    service.queue(null, 20, LocalDate.of(2026, 12, 9), false);

    verify(products)
        .pageReview(
            null,
            21,
            Instant.parse("2026-12-08T15:00:00Z"),
            Instant.parse("2026-12-09T15:00:00Z"),
            false,
            ReviewFilter.NONE);
  }

  @Test
  void editedDayQueueUsesTheSameWindow() {
    service.queue(null, 20, LocalDate.of(2026, 12, 9), true);

    verify(products)
        .pageReview(
            null,
            21,
            Instant.parse("2026-12-08T15:00:00Z"),
            Instant.parse("2026-12-09T15:00:00Z"),
            true,
            ReviewFilter.NONE);
  }

  @Test
  void queueWithoutDayStaysPendingOnly() {
    service.queue(null, 20, null, false);

    verify(products).pageReview(null, 21, null, null, false, ReviewFilter.NONE);
  }

  @Test
  void reportTakedownOfAnAlreadyRemovedProductIsANoOp() {
    stubRow(ProductStatus.TAKEN_DOWN, 3L);

    service.takeDownFromReport(PID, 7L, new TakedownRequest(TakedownReason.IMAGE_THEFT, null));

    verify(products, never()).setTakedown(anyLong(), any(), any(), anyLong());
    verifyNoInteractions(events);
  }

  private void stubRow(ProductStatus status, long version) {
    ProductRow row =
        new ProductRow(
            1L,
            PID,
            55L,
            9L,
            status,
            "Linen shirt",
            "",
            "Kovil",
            "regular",
            "KR",
            39_000L,
            null,
            version,
            null,
            "ko",
            Instant.now(),
            Instant.now(),
            null,
            Instant.EPOCH,
            null);
    when(products.findByPublicId(PID, true)).thenReturn(Optional.of(row));
    when(products.findByPublicId(PID, false)).thenReturn(Optional.of(row));
  }

  @Test
  void dayQueuePassesCategoryAndSellerFilters() {
    UUID seller = UUID.randomUUID();
    when(views.sellerUserIdOf(seller)).thenReturn(java.util.Optional.of(55L));

    service.queue(null, 20, null, false, " outer ", seller);

    verify(products).pageReview(null, 21, null, null, false, new ReviewFilter("outer", 55L));
  }

  @Test
  void unknownSellerFilterMatchesNothing() {
    UUID seller = UUID.randomUUID();
    when(views.sellerUserIdOf(seller)).thenReturn(java.util.Optional.empty());

    service.queue(null, 20, null, false, null, seller);

    verify(products).pageReview(null, 21, null, null, false, new ReviewFilter(null, -1L));
  }
}
