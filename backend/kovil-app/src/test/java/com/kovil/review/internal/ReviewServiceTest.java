package com.kovil.review.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.review.api.ReviewDtos.FitFeedback;
import com.kovil.review.api.ReviewDtos.ReviewRequest;
import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.review.api.ReviewPurchasePort.DeliveredPurchase;
import com.kovil.review.internal.ReviewProductRepository.ProductRef;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ReviewServiceTest {

  private static final long USER = 42L;
  private static final UUID PRODUCT = UUID.randomUUID();

  private ReviewRepository reviews;
  private ReviewStatsRepository stats;
  private ReviewProductRepository products;
  private ReviewPurchasePort purchases;
  private ReviewService service;

  @BeforeEach
  void setUp() {
    reviews = mock(ReviewRepository.class);
    stats = mock(ReviewStatsRepository.class);
    products = mock(ReviewProductRepository.class);
    purchases = mock(ReviewPurchasePort.class);
    service =
        new ReviewService(
            reviews,
            stats,
            products,
            purchases,
            mock(RateLimiter.class),
            mock(org.springframework.context.ApplicationEventPublisher.class));
    when(products.findByPublicId(PRODUCT)).thenReturn(Optional.of(new ProductRef(7L, PRODUCT, 9L)));
  }

  @Test
  void nonBuyerIsForbiddenAndNothingIsWritten() {
    when(purchases.findDeliveredPurchase(USER, PRODUCT)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.create(USER, PRODUCT, request()))
        .isInstanceOf(ApiException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.FORBIDDEN);
    verify(reviews, never()).insert(any(), anyLong(), anyLong(), any(), any());
    verify(stats, never()).move(anyLong(), any(), any());
  }

  @Test
  void secondReviewOfSameProductIsConflict() {
    when(purchases.findDeliveredPurchase(USER, PRODUCT))
        .thenReturn(
            Optional.of(new DeliveredPurchase(UUID.randomUUID(), UUID.randomUUID(), 10_000L)));
    when(reviews.insert(any(), eq(7L), eq(USER), any(), any())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.create(USER, PRODUCT, request()))
        .isInstanceOf(ApiException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.CONFLICT);
    verify(stats, never()).move(anyLong(), any(), any());
  }

  @Test
  void foreignPhotoIsRejectedBeforeAnyLookup() {
    ReviewRequest foreign =
        new ReviewRequest(
            4,
            FitFeedback.SMALL,
            null,
            null,
            false,
            "t",
            "b",
            List.of("reviews/1/aaaaaaaa.jpg"),
            null);

    assertThatThrownBy(() -> service.create(USER, PRODUCT, foreign))
        .isInstanceOf(ApiException.class);
    verify(purchases, never()).findDeliveredPurchase(anyLong(), any());
  }

  private static ReviewRequest request() {
    return new ReviewRequest(
        5, FitFeedback.TRUE_TO_SIZE, null, null, false, "t", "b", List.of(), null);
  }
}
