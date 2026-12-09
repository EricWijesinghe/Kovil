package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.AdminCommunityDtos.SanctionKind;
import com.kovil.community.api.CommunityEvents.PostRemoved;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class CommunityModerationServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
  private static final Actor STAFF = new Actor(900L, Set.of());
  private static final UUID POST_UUID = UUID.randomUUID();

  private final CommunityRepository posts = mock(CommunityRepository.class);
  private final CommunityModerationRepository moderation =
      mock(CommunityModerationRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final AuditWriter audit = mock(AuditWriter.class);

  private CommunityModerationService service() {
    return new CommunityModerationService(
        posts, moderation, events, audit, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  private void postIs(String status) {
    when(posts.postRef(POST_UUID)).thenReturn(Optional.of(new PostRef(7L, 3L, status)));
  }

  @Test
  void hidingAPostPublishesRemovalForLoyaltyAndAudits() {
    postIs("VISIBLE");

    service().hide(STAFF, POST_UUID, "other people's photo");

    verify(posts).setStatus(7L, "HIDDEN");
    verify(events).publishEvent(new PostRemoved(3L, 7L));
    verify(audit).append(any(AuditEvent.class));
  }

  @Test
  void deletingAPostPublishesRemoval() {
    postIs("VISIBLE");

    service().delete(STAFF, POST_UUID, "spam");

    verify(posts).setStatus(7L, "DELETED");
    verify(events).publishEvent(new PostRemoved(3L, 7L));
  }

  @Test
  void deletedPostsAreNotFound() {
    postIs("DELETED");

    assertThatThrownBy(() -> service().hide(STAFF, POST_UUID, "x"))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void restoreOnlyWorksOnAHiddenPost() {
    postIs("VISIBLE");

    assertThatThrownBy(() -> service().restore(STAFF, POST_UUID)).isInstanceOf(ApiException.class);
    verify(posts, org.mockito.Mockito.never()).setStatus(anyLong(), any());
  }

  @Test
  void restoreMakesAHiddenPostVisibleWithoutPointEvents() {
    postIs("HIDDEN");

    service().restore(STAFF, POST_UUID);

    verify(posts).setStatus(7L, "VISIBLE");
    verify(events, org.mockito.Mockito.never()).publishEvent(any());
  }

  @Test
  void postingLimitExpiresSevenDaysOut() {
    service().sanction(STAFF, 3L, SanctionKind.POSTING_LIMIT, "spam comments");

    verify(moderation)
        .insertSanction(
            eq(3L),
            eq("POSTING_LIMIT"),
            eq("spam comments"),
            eq(NOW.plus(Duration.ofDays(7))),
            eq(900L),
            eq(NOW));
  }

  @Test
  void suspensionHasNoExpiry() {
    service().sanction(STAFF, 3L, SanctionKind.SUSPENSION, "repeat abuse");

    verify(moderation)
        .insertSanction(eq(3L), eq("SUSPENSION"), eq("repeat abuse"), eq(null), eq(900L), eq(NOW));
  }

  @Test
  void liftingWithoutAnActiveSanctionIsNotFound() {
    when(moderation.liftActive(3L, NOW)).thenReturn(false);

    assertThatThrownBy(() -> service().lift(STAFF, 3L)).isInstanceOf(ProblemException.class);
  }

  @Test
  void restrictedMembersCannotPost() {
    when(moderation.isRestricted(3L, NOW)).thenReturn(true);

    assertThatThrownBy(() -> service().requireCanPost(3L)).isInstanceOf(ApiException.class);
  }

  @Test
  void unrestrictedMembersCanPost() {
    when(moderation.isRestricted(anyLong(), any())).thenReturn(false);

    service().requireCanPost(3L);
  }
}
