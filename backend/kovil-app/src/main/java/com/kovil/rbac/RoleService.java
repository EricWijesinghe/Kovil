package com.kovil.rbac;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Grant and revoke. Each effective change is audited in the same transaction. */
@Service
public class RoleService {

  private static final String TARGET_TYPE = "user";

  private final RoleRepository roles;
  private final AuditWriter audit;
  private final ApplicationEventPublisher events;
  private final RolePermissionService perms;

  RoleService(
      RoleRepository roles,
      AuditWriter audit,
      ApplicationEventPublisher events,
      RolePermissionService perms) {
    this.roles = roles;
    this.audit = audit;
    this.events = events;
    this.perms = perms;
  }

  @Transactional
  public void grant(Actor actor, UUID targetPublicId, Role role) {
    long target = resolve(targetPublicId);
    RoleGuard.check(actor, target, role);
    RoleGuard.checkTarget(actor, roles.rolesOf(target));
    if (roles.grant(target, role, actor.userId())) {
      record(actor, "role.granted", targetPublicId, null, roleJson(role));
    }
  }

  @Transactional
  public void revoke(Actor actor, UUID targetPublicId, Role role) {
    long target = resolve(targetPublicId);
    RoleGuard.check(actor, target, role);
    RoleGuard.checkTarget(actor, roles.rolesOf(target));
    if (roles.revoke(target, role)) {
      if (role == Role.STAFF && roles.presetOf(target).isPresent()) {
        roles.setPreset(target, Optional.empty(), actor.userId());
        perms.evictPreset(target);
      }
      record(actor, "role.revoked", targetPublicId, roleJson(role), null);
      // Sessions end in the same transaction: a demoted user cannot refresh into the old roles.
      events.publishEvent(new UserRoleRemoved(target));
    }
  }

  @Transactional
  public void replace(Actor actor, UUID targetPublicId, Role next) {
    replace(actor, targetPublicId, next, Optional.empty());
  }

  /**
   * Makes {@code next} the user's role in one transaction. The primary role (highest in enum order,
   * as the console shows it) is revoked, then {@code next} granted. A staff preset applies only
   * when {@code next} is STAFF; any other role clears the account's preset. Same guards as grant
   * and revoke, all checked before any write. One audit row when anything changed.
   */
  @Transactional
  public void replace(Actor actor, UUID targetPublicId, Role next, Optional<StaffPreset> preset) {
    long target = resolve(targetPublicId);
    List<Role> held = roles.rolesOf(target);
    Optional<Role> previous = primary(held);
    RoleGuard.check(actor, target, next);
    RoleGuard.checkTarget(actor, held);
    Optional<Role> strip = previous.filter(p -> p != next && p != Role.CUSTOMER);
    if (strip.isPresent()) {
      RoleGuard.check(actor, target, strip.get());
    }
    Optional<StaffPreset> wanted = next == Role.STAFF ? preset : Optional.empty();
    Optional<StaffPreset> before = roles.presetOf(target).flatMap(StaffPreset::parse);
    boolean granted = roles.grant(target, next, actor.userId());
    boolean revoked = strip.isPresent() && roles.revoke(target, strip.get());
    boolean presetChanged = !before.equals(wanted);
    if (presetChanged) {
      roles.setPreset(target, wanted, actor.userId());
      perms.evictPreset(target);
    }
    if (revoked) {
      events.publishEvent(new UserRoleRemoved(target));
    }
    if (granted || revoked || presetChanged) {
      record(
          actor,
          "role.replaced",
          targetPublicId,
          roleJson(previous.orElse(Role.CUSTOMER), before),
          roleJson(next, wanted));
    }
  }

  private static Optional<Role> primary(List<Role> held) {
    return held.isEmpty() ? Optional.empty() : Optional.of(Collections.min(held));
  }

  private long resolve(UUID publicId) {
    return roles.userIdFor(publicId).orElseThrow(() -> ProblemException.notFound("user not found"));
  }

  private void record(Actor actor, String action, UUID target, String before, String after) {
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            TARGET_TYPE,
            target.toString(),
            null,
            before,
            after));
  }

  private static String roleJson(Role role) {
    return "{\"role\":\"" + role.name() + "\"}";
  }

  private static String roleJson(Role role, Optional<StaffPreset> preset) {
    return preset.isEmpty()
        ? roleJson(role)
        : "{\"role\":\"" + role.name() + "\",\"staffPreset\":\"" + preset.get().name() + "\"}";
  }
}
