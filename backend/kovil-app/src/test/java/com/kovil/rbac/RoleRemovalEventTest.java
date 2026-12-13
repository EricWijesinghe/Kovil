package com.kovil.rbac;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class RoleRemovalEventTest {

  private static final long ADMIN_ID = 1L;
  private static final long TARGET_ID = 2L;
  private static final UUID TARGET = UUID.fromString("0196e0a0-0000-7000-8000-000000000002");
  private static final Actor ADMIN = new Actor(ADMIN_ID, Set.of(Role.ADMIN));

  private RoleRepository roles;
  private ApplicationEventPublisher events;
  private RoleService service;

  @BeforeEach
  void setUp() {
    roles = mock(RoleRepository.class);
    events = mock(ApplicationEventPublisher.class);
    service =
        new RoleService(roles, mock(AuditWriter.class), events, mock(RolePermissionService.class));
    when(roles.userIdFor(TARGET)).thenReturn(Optional.of(TARGET_ID));
  }

  @Test
  void revokePublishesRoleRemovedSoSessionsEnd() {
    when(roles.revoke(TARGET_ID, Role.STAFF)).thenReturn(true);

    service.revoke(ADMIN, TARGET, Role.STAFF);

    verify(events).publishEvent(new UserRoleRemoved(TARGET_ID));
  }

  @Test
  void revokeOfNothingPublishesNothing() {
    when(roles.revoke(TARGET_ID, Role.STAFF)).thenReturn(false);

    service.revoke(ADMIN, TARGET, Role.STAFF);

    verify(events, never()).publishEvent(any());
  }

  @Test
  void replaceThatStripsPrimaryPublishesRoleRemoved() {
    when(roles.rolesOf(TARGET_ID)).thenReturn(List.of(Role.STAFF));
    when(roles.grant(TARGET_ID, Role.SELLER, ADMIN_ID)).thenReturn(true);
    when(roles.revoke(TARGET_ID, Role.STAFF)).thenReturn(true);

    service.replace(ADMIN, TARGET, Role.SELLER);

    verify(events).publishEvent(new UserRoleRemoved(TARGET_ID));
  }

  @Test
  void grantOnlyPublishesNothing() {
    when(roles.grant(anyLong(), any(), any())).thenReturn(true);

    service.grant(ADMIN, TARGET, Role.SELLER);

    verify(events, never()).publishEvent(any());
  }
}
