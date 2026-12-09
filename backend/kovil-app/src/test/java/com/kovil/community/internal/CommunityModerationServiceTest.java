package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityEvents;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class CommunityModerationServiceTest {

  private static final UUID POST = UUID.fromString("0190a000-0000-7000-8000-0000000000c1");
  private static final Actor STAFF = new Actor(3L, EnumSet.of(Role.STAFF));

  private final CommunityModerationRepository repo = mock(CommunityModerationRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final CommunityModerationService service =
      new CommunityModerationService(repo, events, audit);

  @Test
  void hideSetsHiddenPublishesRemovalForLoyaltyAndAudits() {
    when(repo.lockPost(POST)).thenReturn(Optional.of(new PostRef(11L, 42L, "VISIBLE")));

    service.hide(STAFF, POST);

    verify(repo).setStatus(11L, "HIDDEN");
    verify(events).publishEvent(new CommunityEvents.PostRemoved(42L, POST, "HIDDEN"));
    verify(audit).append(any(AuditEvent.class));
  }

  @Test
  void deleteSetsDeletedAndPublishesRemoval() {
    when(repo.lockPost(POST)).thenReturn(Optional.of(new PostRef(11L, 42L, "HIDDEN")));

    service.delete(STAFF, POST);

    verify(repo).setStatus(11L, "DELETED");
    verify(events).publishEvent(new CommunityEvents.PostRemoved(42L, POST, "DELETED"));
  }

  @Test
  void repeatingTheSameStatusDoesNothing() {
    when(repo.lockPost(POST)).thenReturn(Optional.of(new PostRef(11L, 42L, "HIDDEN")));

    service.hide(STAFF, POST);

    verify(repo, never()).setStatus(anyLong(), any());
    verify(events, never()).publishEvent(any(Object.class));
  }

  @Test
  void deletedPostCannotBeHidden() {
    when(repo.lockPost(POST)).thenReturn(Optional.of(new PostRef(11L, 42L, "DELETED")));

    assertThatThrownBy(() -> service.hide(STAFF, POST)).isInstanceOf(ProblemException.class);
    verify(repo, never()).setStatus(anyLong(), any());
  }

  @Test
  void unknownPostIsNotFound() {
    when(repo.lockPost(POST)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.delete(STAFF, POST)).isInstanceOf(ProblemException.class);
  }
}
