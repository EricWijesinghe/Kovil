package com.kovil.review.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.review.api.ReviewDtos.ReportAction;
import com.kovil.review.api.ReviewDtos.ReportStatus;
import com.kovil.review.api.ReviewDtos.ReviewStatus;
import com.kovil.review.api.ReviewEvents;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ReviewHoldServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
  private static final UUID ORDER = UUID.randomUUID();

  private final ReviewRepository reviews = mock(ReviewRepository.class);
  private final ReviewEngagementRepository engagement = mock(ReviewEngagementRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final ReviewHoldService holds =
      new ReviewHoldService(
          reviews,
          mock(ReviewStatsRepository.class),
          engagement,
          mock(AuditWriter.class),
          events,
          Clock.fixed(NOW, java.time.ZoneOffset.UTC));

  @Test
  void firstReportHidesPublishedReviewForThirtyDays() {
    ReviewRow row = row(ReviewStatus.PUBLISHED, null);
    when(reviews.lockById(7L)).thenReturn(Optional.of(row));
    when(reviews.findById(7L)).thenReturn(Optional.of(row));

    holds.startHold(7L);

    verify(reviews)
        .updateHold(
            7L,
            ReviewStatus.HIDDEN,
            "Temporarily hidden after a report",
            NOW.plus(Duration.ofDays(30)));
  }

  @Test
  void upheldDecisionKeepsReviewRemovedAndClawsBackPoints() {
    ReviewRow row = row(ReviewStatus.HIDDEN, NOW);
    when(reviews.lockById(7L)).thenReturn(Optional.of(row));
    when(engagement.lockOpenForReview(7L))
        .thenReturn(List.of(mock(ReviewEngagementRepository.ReportRow.class)));
    when(reviews.findById(7L)).thenReturn(Optional.of(row));

    holds.decide(null, 7L, ReportAction.UPHOLD);

    verify(events).publishEvent(new ReviewEvents.ReviewClawedBack(3L, ORDER, 9L));
    verify(engagement).resolveOpenForReview(7L, ReportStatus.UPHELD, null);
    verify(reviews).updateHold(eq(7L), eq(ReviewStatus.HIDDEN), any(), isNull());
  }

  @Test
  void dismissedDecisionRestoresHeldReviewWithoutPointsClawback() {
    ReviewRow row = row(ReviewStatus.HIDDEN, NOW);
    when(reviews.lockById(7L)).thenReturn(Optional.of(row));
    when(engagement.lockOpenForReview(7L))
        .thenReturn(List.of(mock(ReviewEngagementRepository.ReportRow.class)));
    when(reviews.findById(7L)).thenReturn(Optional.of(row));

    holds.decide(null, 7L, ReportAction.DISMISS);

    verify(reviews).updateHold(7L, ReviewStatus.PUBLISHED, null, null);
    verify(engagement).resolveOpenForReview(7L, ReportStatus.DISMISSED, null);
    verify(events, never()).publishEvent(any());
  }

  @Test
  void expiryBeforeTheHoldEndsDoesNothing() {
    ReviewRow held = row(ReviewStatus.HIDDEN, NOW.plusSeconds(1));
    when(reviews.lockById(7L)).thenReturn(Optional.of(held));

    assertThat(holds.expire(7L)).isFalse();
    verify(reviews, never()).updateHold(anyLong(), any(), any(), any());
  }

  private static ReviewRow row(ReviewStatus status, Instant holdUntil) {
    ReviewRow row = mock(ReviewRow.class);
    when(row.id()).thenReturn(7L);
    when(row.publicId()).thenReturn(UUID.randomUUID());
    when(row.productId()).thenReturn(9L);
    when(row.userId()).thenReturn(3L);
    when(row.orderId()).thenReturn(ORDER);
    when(row.status()).thenReturn(status);
    when(row.holdUntil()).thenReturn(holdUntil);
    return row;
  }
}
