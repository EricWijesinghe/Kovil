package com.kovil.community.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.community.api.CommunityEvents.PostWithdrawn;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.ratelimit.RateLimiter;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/**
 * A-13: a post leaving the feed (author delete or report auto-hide) publishes PostWithdrawn once.
 */
class CommunityWithdrawalTest {

  private static final long AUTHOR = 7L;
  private static final long POST = 55L;

  private final CommunityRepository repo = mock(CommunityRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final CommunityService service =
      new CommunityService(repo, mock(RateLimiter.class), events);

  private final UUID publicId = UUID.randomUUID();

  @Test
  void authorDeletePublishesWithdrawal() {
    when(repo.postRef(publicId)).thenReturn(Optional.of(new PostRef(POST, AUTHOR, "VISIBLE")));

    service.deletePost(AUTHOR, publicId);

    verify(repo).setStatus(POST, "DELETED");
    verify(events).publishEvent(new PostWithdrawn(POST, AUTHOR));
  }

  @Test
  void reportBelowThresholdKeepsThePostAndPublishesNothing() {
    when(repo.postRef(publicId)).thenReturn(Optional.of(new PostRef(POST, AUTHOR, "VISIBLE")));
    when(repo.insertReport(anyLong(), anyLong(), anyString())).thenReturn(true);
    when(repo.bumpReportCount(POST)).thenReturn(2L);

    service.report(99L, publicId, "spam");

    verify(repo, never()).setStatus(anyLong(), anyString());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void reportAtThresholdAutoHidesAndPublishesWithdrawal() {
    when(repo.postRef(publicId)).thenReturn(Optional.of(new PostRef(POST, AUTHOR, "VISIBLE")));
    when(repo.insertReport(anyLong(), anyLong(), anyString())).thenReturn(true);
    when(repo.bumpReportCount(POST)).thenReturn(3L);

    service.report(99L, publicId, "fake photo");

    verify(repo).setStatus(POST, "HIDDEN");
    verify(events).publishEvent(new PostWithdrawn(POST, AUTHOR));
  }
}
