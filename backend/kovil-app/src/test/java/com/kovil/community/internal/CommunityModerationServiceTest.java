package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityAdminDtos.RestrictionKind;
import com.kovil.community.api.CommunityEvents;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class CommunityModerationServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final Actor STAFF = new Actor(1L, Set.of(Role.STAFF));
  private static final UUID POST = UUID.randomUUID();

  private final CommunityRepository posts = mock(CommunityRepository.class);
  private final CommunityModerationRepository moderation =
      mock(CommunityModerationRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final CommunityModerationService service =
      new CommunityModerationService(
          posts, moderation, events, audit, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void adminHideReclaimsWithoutTheWindow() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));

    service.hide(STAFF, POST);

    verify(posts).setStatus(5L, "HIDDEN");
    verify(events)
        .publishEvent(
            new CommunityEvents.PostRemoved(9L, POST, CommunityModerationService.ADMIN_HIDDEN));
    verify(audit).append(any(AuditEvent.class));
  }

  @Test
  void restoreRejectsVisiblePosts() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));

    assertThatThrownBy(() -> service.restore(STAFF, POST)).isInstanceOf(ApiException.class);
    verify(moderation, org.mockito.Mockito.never()).resetReports(anyLong());
  }

  @Test
  void restoreReturnsAHiddenPostToTheFeed() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "HIDDEN")));

    service.restore(STAFF, POST);

    verify(posts).setStatus(5L, "VISIBLE");
    verify(moderation).resetReports(5L);
  }

  @Test
  void deleteReasonIsEscapedInTheAuditDetail() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));
    ArgumentCaptor<AuditEvent> captured = ArgumentCaptor.forClass(AuditEvent.class);

    service.delete(STAFF, POST, "say \"hi\"\\\n\u0001");

    verify(audit).append(captured.capture());
    assertThat(captured.getValue().after())
        .isEqualTo("{\"status\":\"DELETED\",\"reason\":\"say \\\"hi\\\"\\\\\\u000a\\u0001\"}");
  }

  @Test
  void keepClearsReportsOnVisiblePosts() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));

    service.keep(STAFF, POST);

    verify(moderation).resetReports(5L);
    verify(audit).append(any(AuditEvent.class));
  }

  @Test
  void keepRejectsHiddenPosts() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "HIDDEN")));

    assertThatThrownBy(() -> service.keep(STAFF, POST)).isInstanceOf(ApiException.class);
  }

  @Test
  void deletedPostsAreNotFoundForStaff() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "DELETED")));

    assertThatThrownBy(() -> service.delete(STAFF, POST, null)).isInstanceOf(ApiException.class);
  }

  @Test
  void postingRestrictionEndsSevenDaysOut() {
    var view = service.restrict(STAFF, 9L, RestrictionKind.POSTING_RESTRICTED, "Spam");

    assertThat(view.endsAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
    verify(moderation)
        .insertRestriction(
            any(),
            eq(9L),
            eq("POSTING_RESTRICTED"),
            eq("Spam"),
            eq(1L),
            eq(NOW.plus(Duration.ofDays(7))));
  }

  @Test
  void suspensionHasNoEndUntilLifted() {
    var view = service.restrict(STAFF, 9L, RestrictionKind.SUSPENDED, "Harassment");

    assertThat(view.endsAt()).isNull();
  }

  @Test
  void liftWithNoOpenSanctionIsNotFound() {
    when(moderation.lift(9L)).thenReturn(0);

    assertThatThrownBy(() -> service.lift(STAFF, 9L)).isInstanceOf(ApiException.class);
  }
}
