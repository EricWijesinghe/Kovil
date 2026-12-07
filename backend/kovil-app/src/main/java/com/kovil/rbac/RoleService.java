package com.kovil.rbac;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Grant and revoke. Each effective change is audited in the same transaction. */
@Service
public class RoleService {

  private static final String TARGET_TYPE = "user";

  private final RoleRepository roles;
  private final AuditWriter audit;

  RoleService(RoleRepository roles, AuditWriter audit) {
    this.roles = roles;
    this.audit = audit;
  }

  @Transactional
  public void grant(Actor actor, UUID targetPublicId, Role role) {
    long target = resolve(targetPublicId);
    RoleGuard.check(actor, target, role);
    if (roles.grant(target, role, actor.userId())) {
      record(actor, "role.granted", targetPublicId, null, roleJson(role));
    }
  }

  @Transactional
  public void revoke(Actor actor, UUID targetPublicId, Role role) {
    long target = resolve(targetPublicId);
    RoleGuard.check(actor, target, role);
    if (roles.revoke(target, role)) {
      record(actor, "role.revoked", targetPublicId, roleJson(role), null);
    }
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
}
