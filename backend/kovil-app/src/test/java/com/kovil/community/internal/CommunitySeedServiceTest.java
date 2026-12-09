package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityDtos.NewSeedPost;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CommunitySeedServiceTest {

  private static final Actor OPERATOR = new Actor(5L, Set.of(Role.ADMIN));
  private static final UUID POST = UUID.fromString("0190a000-0000-7000-8000-00000000f001");

  private final CommunityRepository repo = mock(CommunityRepository.class);
  private final RateLimiter limiter = mock(RateLimiter.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final CommunityService service = new CommunityService(repo, limiter, audit);

  @Test
  void seedPostIsWrittenAsOperatorPinnedAndAudited() {
    when(repo.insertPost(
            eq(5L), eq("OOTD"), eq("Layer for -10°C"), eq(null), any(), eq(true), eq(true)))
        .thenReturn(77L);

    UUID id =
        service.createSeedPost(
            OPERATOR, new NewSeedPost(null, "Layer for -10°C", null, List.of(), true));

    assertThat(id).isNotNull();
    verify(repo)
        .insertPost(
            eq(5L), eq("OOTD"), eq("Layer for -10°C"), eq(null), eq(id), eq(true), eq(true));
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo("COMMUNITY_SEED_CREATE");
    assertThat(event.getValue().actorId()).isEqualTo(5L);
  }

  @Test
  void seedPostRejectsBlankBody() {
    assertThatThrownBy(
            () ->
                service.createSeedPost(
                    OPERATOR, new NewSeedPost("QUESTION", " ", null, List.of(), false)))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertPost(anyLong(), any(), any(), any(), any(), anyBool(), anyBool());
  }

  @Test
  void pinningOnlyAppliesToOperatorPosts() {
    when(repo.postRef(POST))
        .thenReturn(java.util.Optional.of(new PostRef(3L, 8L, "VISIBLE", false)));

    assertThatThrownBy(() -> service.setSeedPinned(OPERATOR, POST, true))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).setPinned(anyLong(), anyBool());
    verify(audit, never()).append(any());
  }

  @Test
  void pinningAnOperatorPostWritesAndAudits() {
    when(repo.postRef(POST))
        .thenReturn(java.util.Optional.of(new PostRef(3L, 5L, "VISIBLE", true)));

    service.setSeedPinned(OPERATOR, POST, true);

    verify(repo).setPinned(3L, true);
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo("COMMUNITY_PIN");
    assertThat(event.getValue().targetId()).isEqualTo(POST.toString());
  }

  @Test
  void deletedPostCannotBePinned() {
    when(repo.postRef(POST))
        .thenReturn(java.util.Optional.of(new PostRef(3L, 5L, "DELETED", true)));

    assertThatThrownBy(() -> service.setSeedPinned(OPERATOR, POST, true))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).setPinned(anyLong(), anyBool());
  }

  private static boolean anyBool() {
    return org.mockito.ArgumentMatchers.anyBoolean();
  }
}
