package com.kovil.loyalty.internal;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.kovil.community.api.CommunityEvents;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** Admin delete reclaims OOTD points only inside the policy window; admin hide does not. */
class LoyaltyListenersPostRemovedTest {

  private static final long AUTHOR = 7L;
  private static final UUID POST = UUID.fromString("0190b000-0000-7000-8000-000000000001");
  private static final Instant EARNED_AT = Instant.parse("2026-01-01T00:00:00Z");

  private final ActivityPoints activity = mock(ActivityPoints.class);

  private LoyaltyListeners listeners(Instant now) {
    Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    return new LoyaltyListeners(
        null, null, null, activity, null, clock, mock(ApplicationEventPublisher.class));
  }

  @Test
  void adminDeleteInsideWindowUsesWindowedReclaim() {
    Instant now = EARNED_AT.plus(Duration.ofDays(12));

    listeners(now).onPostRemoved(new CommunityEvents.PostRemoved(AUTHOR, POST, "DELETED"));

    verify(activity).reclaimOotd(AUTHOR, POST, now);
    verify(activity, never()).reclaimOotdHiddenByAdmin(anyLong(), eq(POST));
  }

  @Test
  void adminDeleteOutsideWindowStillRoutesThroughTheWindow() {
    // The window arithmetic itself is covered by ActivityPointsTest.deletedOotdAfterThirtyDays.
    Instant now = EARNED_AT.plus(Duration.ofDays(31));

    listeners(now).onPostRemoved(new CommunityEvents.PostRemoved(AUTHOR, POST, "DELETED"));

    verify(activity).reclaimOotd(AUTHOR, POST, now);
    verify(activity, never()).reclaimOotdHiddenByAdmin(anyLong(), eq(POST));
  }

  @Test
  void adminHideSkipsTheWindow() {
    Instant now = EARNED_AT.plus(Duration.ofDays(400));

    listeners(now).onPostRemoved(new CommunityEvents.PostRemoved(AUTHOR, POST, "ADMIN_HIDDEN"));

    verify(activity).reclaimOotdHiddenByAdmin(AUTHOR, POST);
    verify(activity, never()).reclaimOotd(anyLong(), eq(POST), eq(now));
  }
}
