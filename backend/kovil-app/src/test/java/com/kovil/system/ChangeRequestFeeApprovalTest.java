package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.registry.SettingCatalog;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/**
 * Approving a queued fee-key change re-checks settlement:fee:manage and refuses with an audit row.
 */
class ChangeRequestFeeApprovalTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final String KEY = "fees.pg.tossContractRateBp";
  private static final String FEE = "settlement:fee:manage";
  private static final Actor DEVELOPER = new Actor(1L, Set.of(Role.DEVELOPER));

  private final UUID id = UUID.randomUUID();
  private final ChangeRequestRepository changes = mock(ChangeRequestRepository.class);
  private final SettingsRepository settings = mock(SettingsRepository.class);
  private final SettingWriter writer = mock(SettingWriter.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final RolePermissionService rolePermissions = mock(RolePermissionService.class);
  private final StepUpVerifier stepUp = mock(StepUpVerifier.class);
  private final SettingRegistry registry =
      new SettingRegistry(SettingCatalog.ALL, new MockEnvironment());
  private final ChangeRequestService service =
      new ChangeRequestService(
          Clock.fixed(NOW, ZoneOffset.UTC),
          changes,
          settings,
          writer,
          registry,
          audit,
          stepUp,
          mock(IntegrationSecrets.class),
          rolePermissions);

  private void givenApprovableRequest() {
    when(stepUp.consume(any(), anyString())).thenReturn(true);
    when(changes.find(id))
        .thenReturn(
            Optional.of(
                new ChangeRequest(
                    id, KEY, SettingJson.of("30"), "PENDING", NOW, NOW.minusSeconds(3600), null)));
    Map<String, Setting> rows = new HashMap<>();
    rows.put(KEY, new Setting(KEY, SettingJson.of(""), false, NOW, null));
    when(settings.lockForUpdate(anyCollection())).thenReturn(rows);
    when(changes.markApplied(any(), any())).thenReturn(true);
  }

  @Test
  void approverWithoutFeeAuthorityIsRefusedWithAuditRow() {
    givenApprovableRequest();
    when(rolePermissions.permissionsFor(any(), anyLong())).thenReturn(Set.of("setting:write"));

    assertThatThrownBy(() -> service.apply(DEVELOPER, id, "tok"))
        .isInstanceOf(ChangeRequestService.FeeAuthorityRefused.class);
    verify(audit).append(any());
    verify(changes, never()).markApplied(any(), any());
    verify(writer, never()).write(anyLong(), any(), any());
  }

  @Test
  void approverWithFeeAuthorityApplies() {
    givenApprovableRequest();
    when(rolePermissions.permissionsFor(any(), anyLong())).thenReturn(Set.of(FEE));

    service.apply(DEVELOPER, id, "tok");

    verify(writer).write(anyLong(), any(), any());
  }
}
