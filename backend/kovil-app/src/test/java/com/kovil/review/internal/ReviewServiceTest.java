package com.kovil.review.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.review.api.ReviewDtos.FitFeedback;
import com.kovil.review.api.ReviewDtos.ReviewRequest;
import com.kovil.review.api.ReviewEvents;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class ReviewServiceTest {

  private static final long USER = 42L;
  private static final UUID PRODUCT = UUID.randomUUID();

  private ReviewRepository reviews;
  private ReviewStatsRepository stats;
  private ReviewProductRepository products;
  private ReviewPurchasePort purchases;
  private ReviewService service;
  private MediaApi media;
  private ApplicationEventPublisher events;

  @BeforeEach
  void setUp() {
    reviews = mock(ReviewRepository.class);
    stats = mock(ReviewStatsRepository.class);
    products = mock(ReviewProductRepository.class);
    purchases = mock(ReviewPurchasePort.class);
    media = mock(MediaApi.class);
    events = mock(ApplicationEventPublisher.class);
    service =
        new ReviewService(
            reviews, stats, products, purchases, mock(RateLimiter.class), events, media);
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

  @Test
  void mediaPhotosAreCheckedStoredAndCountAsAPhotoReview() {
    UUID photo = UUID.fromString("0190a000-0000-7000-8000-0000000000aa");
    UUID order = UUID.randomUUID();
    when(purchases.findDeliveredPurchase(USER, PRODUCT))
        .thenReturn(Optional.of(new DeliveredPurchase(order, UUID.randomUUID(), 30_000L)));
    when(reviews.insert(any(), eq(7L), eq(USER), any(), any())).thenReturn(Optional.of(5L));
    when(reviews.findById(5L)).thenReturn(Optional.of(mock(ReviewRow.class)));
    ReviewRequest withPhoto =
        new ReviewRequest(
            5,
            null,
            null,
            null,
            false,
            null,
            "Great stretch and the long length is perfect.",
            List.of(),
            null,
            List.of(photo));

    service.create(USER, PRODUCT, withPhoto);

    verify(media).requireReadyOwned(USER, MediaPurpose.REVIEW, List.of(photo));
    verify(reviews).replaceMedia(5L, List.of(photo.toString()));
    verify(events)
        .publishEvent(new ReviewEvents.ReviewPublished(USER, order, 7L, true, 45, 30_000L));
  }

  private static ReviewRequest request() {
    return new ReviewRequest(
        5, FitFeedback.TRUE_TO_SIZE, null, null, false, "t", "b", List.of(), null);
  }
}
