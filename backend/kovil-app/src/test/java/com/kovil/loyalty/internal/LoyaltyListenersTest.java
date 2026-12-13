package com.kovil.loyalty.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.review.api.ReviewEvents;
import java.time.Clock;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class LoyaltyListenersTest {

  private final ActivityPoints activity = mock(ActivityPoints.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final LoyaltyListeners listeners =
      new LoyaltyListeners(
          mock(OrderPointsService.class),
          mock(LoyaltyLedger.class),
          mock(LoyaltyService.class),
          activity,
          mock(LoyaltyPointsProperties.class),
          Clock.systemUTC(),
          events);

  @Test
  void announcesRewardWhenTheReviewEarnWasGranted() {
    UUID order = UUID.randomUUID();
    when(activity.earnReview(any())).thenReturn(true);

    listeners.onReviewPublished(new ReviewEvents.ReviewPublished(7L, order, 9L, true, 40, 12_000L));

    verify(events).publishEvent(new ReviewEvents.ReviewRewarded(7L, order, 9L));
  }

  @Test
  void staysSilentWhenNoEarnWasGranted() {
    when(activity.earnReview(any())).thenReturn(false);

    listeners.onReviewPublished(
        new ReviewEvents.ReviewPublished(7L, UUID.randomUUID(), 9L, false, 0, 12_000L));

    verify(events, never()).publishEvent(any(ReviewEvents.ReviewRewarded.class));
    verify(activity).earnReview(argThat(e -> e.userId() == 7L && e.paidKrw() == 12_000L));
  }
}
