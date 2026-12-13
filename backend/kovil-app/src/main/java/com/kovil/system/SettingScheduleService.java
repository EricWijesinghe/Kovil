package com.kovil.system;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.system.registry.SettingCatalog;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import com.kovil.system.registry.SettingValidator;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

/**
 * Scheduled setting changes. A due change is re-validated at apply time. Changes that are critical
 * or move in a dangerous direction are queued as change requests instead of applied.
 */
@Service
public class SettingScheduleService {

  private static final Logger LOG = LoggerFactory.getLogger(SettingScheduleService.class);
  static final Duration MIN_LEAD = Duration.ofMinutes(5);
  static final Duration MAX_LEAD = Duration.ofDays(30);
  static final int BATCH = 50;
  private static final int LIST_LIMIT = 100;

  private final Clock clock;
  private final SettingScheduleRepository schedules;
  private final SettingsRepository settings;
  private final SettingRegistry registry;
  private final SettingChangePlanner planner;
  private final SettingRules rules;
  private final SettingWriter writer;
  private final ChangeRequestService changes;
  private final AuditWriter audit;
  private final RolePermissionService rolePermissions;
  private final UserAccounts users;
  private final TransactionTemplate tx;

  SettingScheduleService(
      Clock clock,
      SettingScheduleRepository schedules,
      SettingsRepository settings,
      SettingRegistry registry,
      SettingChangePlanner planner,
      SettingRules rules,
      SettingWriter writer,
      ChangeRequestService changes,
      AuditWriter audit,
      RolePermissionService rolePermissions,
      UserAccounts users,
      PlatformTransactionManager txManager) {
    this.clock = clock;
    this.schedules = schedules;
    this.settings = settings;
    this.registry = registry;
    this.planner = planner;
    this.rules = rules;
    this.writer = writer;
    this.changes = changes;
    this.audit = audit;
    this.rolePermissions = rolePermissions;
    this.users = users;
    this.tx = new TransactionTemplate(txManager);
  }

  @Transactional
  public SettingSchedule create(Actor actor, String key, JsonNode value, Instant applyAt) {
    SettingSpec spec =
        registry.spec(key).orElseThrow(() -> ProblemException.notFound("setting not found"));
    if (!CriticalGuard.canEdit(actor, spec)) {
      throw ProblemException.forbidden(key + ": not editable by this role");
    }
    Instant now = clock.instant();
    if (applyAt.isBefore(now.plus(MIN_LEAD)) || applyAt.isAfter(now.plus(MAX_LEAD))) {
      throw SettingsService.validation("apply_at must be 5 minutes to 30 days ahead");
    }
    validateValue(spec, value);
    UUID id = Ids.newUuidV7();
    schedules.insert(id, key, value.toString(), applyAt, actor.userId(), now);
    return schedules.find(id).orElseThrow();
  }

  @Transactional
  public SettingSchedule cancel(Actor actor, UUID id) {
    SettingSchedule row =
        schedules.find(id).orElseThrow(() -> ProblemException.notFound("schedule not found"));
    registry
        .spec(row.key())
        .filter(spec -> CriticalGuard.canEdit(actor, spec))
        .orElseThrow(() -> ProblemException.forbidden("not editable by this role"));
    if (!schedules.cancel(id)) {
      throw ProblemException.conflict(ProblemException.ILLEGAL_TRANSITION, "schedule not pending");
    }
    return schedules.find(id).orElseThrow();
  }

  @Transactional(readOnly = true)
  public List<SettingSchedule> list() {
    return schedules.list(LIST_LIMIT);
  }

  /** Called by the scheduler. Each due row runs in its own transaction. */
  public void applyDue(Instant now) {
    for (UUID id : schedules.dueIds(now, BATCH)) {
      try {
        tx.executeWithoutResult(status -> applyOne(id, now));
      } catch (RuntimeException e) {
        LOG.warn("scheduled setting {} not applied, retrying next run", id, e);
      }
    }
  }

  void applyOne(UUID id, Instant now) {
    SettingSchedule due = schedules.findPendingForUpdate(id).orElse(null);
    if (due == null) {
      return;
    }
    Map<String, Setting> locked = settings.lockForUpdate(rules.lockSet(List.of(due.key())));
    List<SettingChange> diff;
    try {
      diff = planner.plan(Map.of(due.key(), due.value()), locked);
      rules.check(diff, locked);
    } catch (IllegalArgumentException e) {
      schedules.markFailed(id, e.getMessage());
      return;
    }
    if (diff.isEmpty()) {
      schedules.markApplied(id, now, null);
      return;
    }
    applyChange(due, diff.getFirst(), now);
  }

  private void applyChange(SettingSchedule due, SettingChange change, Instant now) {
    if (SettingCatalog.FEE_MANAGED.containsKey(due.key()) && !creatorHoldsFeeAuthority(due)) {
      audit.append(
          new AuditEvent(
              due.createdBy(),
              null,
              "settings.schedule.refused",
              SettingWriter.TARGET_TYPE,
              due.key(),
              null,
              null,
              null));
      schedules.markFailed(due.id(), "fee authority missing at apply");
      return;
    }
    if (change.critical() || change.dangerous()) {
      if (changes.hasPending(due.key())) {
        schedules.markFailed(due.id(), "change already pending");
        return;
      }
      Actor creator = new Actor(due.createdBy(), Set.of());
      var cr = changes.enqueue(creator, due.key(), change.newStored(), null);
      schedules.markApplied(due.id(), now, cr.id());
      return;
    }
    String reason = "scheduled:" + due.createdBy();
    writer.write(due.createdBy(), null, SettingsService.toWrite(change, reason, null));
    schedules.markApplied(due.id(), now, null);
  }

  /**
   * Re-checks the creator's current roles: the fee authority may have been revoked since
   * scheduling.
   */
  private boolean creatorHoldsFeeAuthority(SettingSchedule due) {
    Optional<UserAccount> creator = users.findById(due.createdBy());
    if (creator.map(UserAccount::status).orElse(null) != UserStatus.ACTIVE) {
      return false;
    }
    Set<Role> roles = creator.get().roles();
    return rolePermissions
        .permissionsFor(roles, due.createdBy())
        .contains(SettingCatalog.FEE_MANAGED.get(due.key()));
  }

  private static void validateValue(SettingSpec spec, JsonNode value) {
    if (!SettingJson.isSet(value)) {
      return;
    }
    try {
      SettingValidator.validate(spec, value);
    } catch (IllegalArgumentException e) {
      throw SettingsService.validation(e.getMessage());
    }
  }
}
