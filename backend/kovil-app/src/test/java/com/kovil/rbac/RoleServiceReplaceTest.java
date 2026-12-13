package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class RoleServiceReplaceTest {

  private static final long ADMIN_ID = 1L;
  private static final long TARGET_ID = 2L;
  private static final UUID TARGET = UUID.fromString("0196e0a0-0000-7000-8000-000000000002");

  private RoleRepository roles;
  private AuditWriter audit;
  private ApplicationEventPublisher events;
  private RoleService service;

  @BeforeEach
  void setUp() {
    roles = mock(RoleRepository.class);
    audit = mock(AuditWriter.class);
    events = mock(ApplicationEventPublisher.class);
    service = new RoleService(roles, audit, events, mock(RolePermissionService.class));
    when(roles.userIdFor(TARGET)).thenReturn(Optional.of(TARGET_ID));
  }

  @Test
  void adminCannotReplaceWithDeveloperAndNothingIsWritten() {
    when(roles.rolesOf(TARGET_ID)).thenReturn(List.of(Role.STAFF));
    Actor admin = new Actor(ADMIN_ID, Set.of(Role.ADMIN));

    assertThatThrownBy(() -> service.replace(admin, TARGET, Role.DEVELOPER))
        .isInstanceOf(ProblemException.class);
    verify(roles, never()).grant(anyLong(), any(), any());
    verify(roles, never()).revoke(anyLong(), any());
    verifyNoMoreInteractions(audit);
  }

  @Test
  void adminCannotStripDeveloperPrimaryEvenWhenNextIsAllowed() {
    when(roles.rolesOf(TARGET_ID)).thenReturn(List.of(Role.DEVELOPER));
    Actor admin = new Actor(ADMIN_ID, Set.of(Role.ADMIN));

    assertThatThrownBy(() -> service.replace(admin, TARGET, Role.STAFF))
        .isInstanceOf(ProblemException.class);
    verify(roles, never()).grant(anyLong(), any(), any());
    verify(roles, never()).revoke(anyLong(), any());
    verifyNoMoreInteractions(audit);
  }

  @Test
  void replaceGrantsNextRevokesPrimaryAndAuditsOnce() {
    when(roles.rolesOf(TARGET_ID)).thenReturn(List.of(Role.STAFF, Role.CUSTOMER));
    when(roles.grant(eq(TARGET_ID), eq(Role.SELLER), any())).thenReturn(true);
    when(roles.revoke(TARGET_ID, Role.STAFF)).thenReturn(true);
    Actor admin = new Actor(ADMIN_ID, Set.of(Role.ADMIN));

    service.replace(admin, TARGET, Role.SELLER);

    verify(roles).grant(TARGET_ID, Role.SELLER, ADMIN_ID);
    verify(roles).revoke(TARGET_ID, Role.STAFF);
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo("role.replaced");
    assertThat(event.getValue().before()).isEqualTo("{\"role\":\"STAFF\"}");
    assertThat(event.getValue().after()).isEqualTo("{\"role\":\"SELLER\"}");
  }

  @Test
  void customerPrimaryIsNotStripped() {
    when(roles.rolesOf(TARGET_ID)).thenReturn(List.of(Role.CUSTOMER));
    when(roles.grant(eq(TARGET_ID), eq(Role.STAFF), any())).thenReturn(true);
    Actor admin = new Actor(ADMIN_ID, Set.of(Role.ADMIN));

    service.replace(admin, TARGET, Role.STAFF);

    verify(roles, never()).revoke(anyLong(), any());
  }

  @Test
  void staffPresetIsStoredAndAuditedWithTheRole() {
    when(roles.rolesOf(TARGET_ID)).thenReturn(List.of(Role.CUSTOMER));
    when(roles.grant(eq(TARGET_ID), eq(Role.STAFF), any())).thenReturn(true);
    Actor admin = new Actor(ADMIN_ID, Set.of(Role.ADMIN));

    service.replace(admin, TARGET, Role.STAFF, Optional.of(StaffPreset.REVIEW));

    verify(roles).setPreset(TARGET_ID, Optional.of(StaffPreset.REVIEW), ADMIN_ID);
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().after())
        .isEqualTo("{\"role\":\"STAFF\",\"staffPreset\":\"REVIEW\"}");
  }

  @Test
  void leavingStaffClearsThePreset() {
    when(roles.rolesOf(TARGET_ID)).thenReturn(List.of(Role.STAFF));
    when(roles.presetOf(TARGET_ID)).thenReturn(Optional.of("CS"));
    when(roles.grant(eq(TARGET_ID), eq(Role.FINANCE), any())).thenReturn(true);
    when(roles.revoke(TARGET_ID, Role.STAFF)).thenReturn(true);
    Actor developer = new Actor(ADMIN_ID, Set.of(Role.DEVELOPER));

    service.replace(developer, TARGET, Role.FINANCE, Optional.of(StaffPreset.REVIEW));

    verify(roles).setPreset(TARGET_ID, Optional.empty(), ADMIN_ID);
  }
}
