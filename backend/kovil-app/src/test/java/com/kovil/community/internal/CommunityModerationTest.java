package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityDtos.ModerationAction;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.api.CommunityEvents;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.Limit;
import com.kovil.translation.api.TranslationApi;
import com.kovil.trust.api.TrustStatus;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class CommunityModerationTest {

  private static final long AUTHOR = 7L;
  private static final UUID POST = UUID.fromString("0190a000-0000-7000-8000-000000000001");
  private static final Actor STAFF = new Actor(99L, Set.of(Role.STAFF));

  private final CommunityRepository repo = mock(CommunityRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final TrustStatus trust = mock(TrustStatus.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private CommunityService service;

  @BeforeEach
  void setUp() {
    service =
        new CommunityService(
            repo, mock(RateLimiter.class), mock(TranslationApi.class), events, trust, audit);
  }

  @Test
  void hideSetsHiddenAuditsAndReclaimsThroughPostRemoved() {
    when(repo.postRef(POST)).thenReturn(Optional.of(new PostRef(1L, AUTHOR, "VISIBLE")));

    service.moderate(STAFF, POST, ModerationAction.HIDE);

    verify(repo).setStatus(1L, "HIDDEN");
    verify(events).publishEvent(new CommunityEvents.PostRemoved(AUTHOR, POST, "HIDDEN"));
    verify(audit).append(argThat(e -> "COMMUNITY_POST_HIDDEN".equals(e.action())));
  }

  @Test
  void deleteSetsDeletedAndPublishesDeletedCause() {
    when(repo.postRef(POST)).thenReturn(Optional.of(new PostRef(1L, AUTHOR, "HIDDEN")));

    service.moderate(STAFF, POST, ModerationAction.DELETE);

    verify(repo).setStatus(1L, "DELETED");
    verify(events).publishEvent(new CommunityEvents.PostRemoved(AUTHOR, POST, "DELETED"));
  }

  @Test
  void repeatedActionIsANoOp() {
    when(repo.postRef(POST)).thenReturn(Optional.of(new PostRef(1L, AUTHOR, "HIDDEN")));

    service.moderate(STAFF, POST, ModerationAction.HIDE);

    verify(repo, never()).setStatus(anyLong(), any());
    verify(events, never()).publishEvent(any());
    verify(audit, never()).append(any());
  }

  @Test
  void hidingADeletedPostIsRefused() {
    when(repo.postRef(POST)).thenReturn(Optional.of(new PostRef(1L, AUTHOR, "DELETED")));

    assertThatThrownBy(() -> service.moderate(STAFF, POST, ModerationAction.HIDE))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.CONFLICT));
    verify(repo, never()).setStatus(anyLong(), any());
  }

  @Test
  void unknownPostIsNotFound() {
    when(repo.postRef(POST)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.moderate(STAFF, POST, ModerationAction.DELETE))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).setStatus(anyLong(), any());
  }

  @Test
  void postingRestrictedAccountCannotPost() {
    when(trust.postingRestricted(AUTHOR)).thenReturn(true);

    assertThatThrownBy(() -> service.createPost(AUTHOR, question()))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(HttpStatus.FORBIDDEN));
    verify(repo, never()).insertPost(anyLong(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void reportQueueIsCursorPagedNewestFirst() {
    when(repo.reportedPosts(anyLong(), anyInt())).thenReturn(List.of());

    assertThat(service.reportedPosts(null, null).items()).isEmpty();
    verify(repo).reportedPosts(Long.MAX_VALUE, Limit.clamp(null) + 1);
  }

  private static NewPost question() {
    return new NewPost("QUESTION", "SIZE", "hello", null, List.of(), "en");
  }
}
