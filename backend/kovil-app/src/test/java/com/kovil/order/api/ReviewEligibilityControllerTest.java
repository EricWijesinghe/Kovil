package com.kovil.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.review.api.ReviewPurchasePort.DeliveredPurchase;
import com.kovil.review.api.ReviewStatusPort;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

class ReviewEligibilityControllerTest {

  private static final UUID PRODUCT = UUID.fromString("0190a000-0000-7000-8000-000000000010");
  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000011");
  private static final UUID SELLER_ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000012");

  private ReviewPurchasePort purchases;
  private ReviewStatusPort reviewStatus;
  private ReviewEligibilityController controller;
  private Authentication authentication;

  @BeforeEach
  void setUp() {
    purchases = mock(ReviewPurchasePort.class);
    reviewStatus = mock(ReviewStatusPort.class);
    controller = new ReviewEligibilityController(purchases, reviewStatus);
    authentication = mock(Authentication.class);
    when(authentication.getName()).thenReturn("11");
  }

  @Test
  void alreadyReviewedIsIneligibleWithoutPurchaseLookup() {
    when(reviewStatus.hasReviewed(11L, PRODUCT)).thenReturn(true);

    var result = controller.get(authentication, PRODUCT);

    assertThat(result.eligible()).isFalse();
    assertThat(result.reason()).isEqualTo("ALREADY_REVIEWED");
    assertThat(result.orderId()).isNull();
    verify(purchases, never()).findDeliveredPurchase(anyLong(), any());
  }

  @Test
  void deliveredBuyerWhoNotReviewedIsEligible() {
    when(reviewStatus.hasReviewed(11L, PRODUCT)).thenReturn(false);
    when(purchases.findDeliveredPurchase(11L, PRODUCT))
        .thenReturn(Optional.of(new DeliveredPurchase(ORDER, SELLER_ORDER)));

    var result = controller.get(authentication, PRODUCT);

    assertThat(result.eligible()).isTrue();
    assertThat(result.reason()).isNull();
    assertThat(result.orderId()).isEqualTo(ORDER);
    assertThat(result.sellerOrderId()).isEqualTo(SELLER_ORDER);
  }

  @Test
  void nonBuyerIsIneligibleNotPurchased() {
    when(reviewStatus.hasReviewed(11L, PRODUCT)).thenReturn(false);
    when(purchases.findDeliveredPurchase(11L, PRODUCT)).thenReturn(Optional.empty());

    var result = controller.get(authentication, PRODUCT);

    assertThat(result.eligible()).isFalse();
    assertThat(result.reason()).isEqualTo("NOT_PURCHASED");
  }
}
