package com.kovil.review.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.review.api.ReviewDtos.ReportReason;
import com.kovil.review.api.ReviewDtos.ReportStatus;
import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.review.internal.ReviewEngagementRepository.ReportRow;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** openReports issues one review lookup and one media batch per page, never one per report. */
class ReviewModerationOpenReportsTest {

  @Test
  void pageLoadsReviewsInOneBatch() {
    ReviewRepository reviews = mock(ReviewRepository.class);
    ReviewEngagementRepository engagement = mock(ReviewEngagementRepository.class);
    ReviewModerationService service =
        new ReviewModerationService(
            reviews,
            mock(ReviewStatsRepository.class),
            engagement,
            mock(AuditWriter.class),
            mock(ReviewHoldService.class));
    ReviewRow first = mock(ReviewRow.class);
    ReviewRow second = mock(ReviewRow.class);
    when(first.id()).thenReturn(101L);
    when(second.id()).thenReturn(102L);
    when(engagement.listOpen(anyLong(), anyInt()))
        .thenReturn(List.of(report(1L, 101L), report(2L, 102L), report(3L, 101L)));
    when(reviews.findAllByIds(any())).thenReturn(Map.of(101L, first, 102L, second));
    when(reviews.views(any()))
        .thenReturn(
            List.of(mock(ReviewView.class), mock(ReviewView.class), mock(ReviewView.class)));

    var page = service.openReports(null, 10);

    assertThat(page.items()).hasSize(3);
    verify(reviews, times(1)).findAllByIds(List.of(101L, 102L));
    verify(reviews, never()).findById(anyLong());
  }

  private static ReportRow report(long id, long reviewId) {
    return new ReportRow(
        id, UUID.randomUUID(), reviewId, ReportReason.SPAM, null, ReportStatus.OPEN, Instant.EPOCH);
  }
}
