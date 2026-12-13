package com.kovil.system;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.security.Role;
import com.kovil.system.registry.SettingCatalog;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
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
import org.springframework.transaction.PlatformTransactionManager;

/** A scheduled fee-key change re-checks the creator's fee authority at apply time. */
class SettingScheduleFeeRecheckTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final String KEY = "fees.pg.tossContractRateBp";
  private static final String FEE = "settlement:fee:manage";
  private static final long CREATOR = 7L;

  private final UUID id = UUID.randomUUID();
  private final SettingScheduleRepository schedules = mock(SettingScheduleRepository.class);
  private final SettingsRepository settings = mock(SettingsRepository.class);
  private final SettingWriter writer = mock(SettingWriter.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final RolePermissionService rolePermissions = mock(RolePermissionService.class);
  private final UserAccounts users = mock(UserAccounts.class);
  private final SettingRegistry registry =
      new SettingRegistry(SettingCatalog.ALL, new MockEnvironment());
  private final SettingChangePlanner planner = new SettingChangePlanner(registry);
  private final SettingScheduleService service =
      new SettingScheduleService(
          Clock.fixed(NOW, ZoneOffset.UTC),
          schedules,
          settings,
          registry,
          planner,
          new SettingRules(registry, planner),
          writer,
          mock(ChangeRequestService.class),
          audit,
          rolePermissions,
          users,
          mock(PlatformTransactionManager.class));

  private void givenDueFeeChange() {
    when(schedules.findPendingForUpdate(id))
        .thenReturn(
            Optional.of(
                new SettingSchedule(
                    id,
                    KEY,
                    SettingJson.of("30"),
                    NOW,
                    CREATOR,
                    "PENDING",
                    null,
                    null,
                    null,
                    NOW)));
    Map<String, Setting> rows = new HashMap<>();
    rows.put(KEY, new Setting(KEY, SettingJson.of(""), false, NOW, null));
    when(settings.lockForUpdate(anyCollection())).thenReturn(rows);
    when(users.findById(CREATOR))
        .thenReturn(
            Optional.of(
                new UserAccount(
                    CREATOR, UUID.randomUUID(), "n", "ko", UserStatus.ACTIVE, Set.of(Role.ADMIN))));
  }

  @Test
  void revokedFeeAuthorityRefusesWithAuditAndNoWrite() {
    givenDueFeeChange();
    when(rolePermissions.permissionsFor(any(), anyLong())).thenReturn(Set.of("setting:write"));

    service.applyOne(id, NOW);

    verify(writer, never()).write(anyLong(), any(), any());
    verify(audit).append(any());
    verify(schedules).markFailed(eq(id), anyString());
  }

  @Test
  void suspendedCreatorIsRefusedEvenWithFeeRole() {
    givenDueFeeChange();
    when(users.findById(CREATOR))
        .thenReturn(
            Optional.of(
                new UserAccount(
                    CREATOR, UUID.randomUUID(), "n", "ko", UserStatus.LOCKED, Set.of(Role.ADMIN))));
    when(rolePermissions.permissionsFor(any(), anyLong())).thenReturn(Set.of(FEE));

    service.applyOne(id, NOW);

    verify(writer, never()).write(anyLong(), any(), any());
    verify(schedules).markFailed(eq(id), anyString());
  }

  @Test
  void heldFeeAuthorityAppliesTheChange() {
    givenDueFeeChange();
    when(rolePermissions.permissionsFor(any(), anyLong())).thenReturn(Set.of(FEE));

    service.applyOne(id, NOW);

    verify(writer).write(eq(CREATOR), isNull(), any());
    verify(schedules).markApplied(eq(id), any(), isNull());
  }
}
