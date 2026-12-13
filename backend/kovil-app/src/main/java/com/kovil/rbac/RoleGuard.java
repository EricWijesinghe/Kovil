package com.kovil.rbac;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.util.Collection;
import org.springframework.http.HttpStatus;

/** ADR-012 rules for granting or revoking a role, with spec default 7 (총괄 adds admins). Pure. */
final class RoleGuard {

  private RoleGuard() {}

  static void check(Actor actor, long targetUserId, Role role) {
    if (actor.userId() == targetUserId) {
      throw forbidden("nobody edits own roles");
    }
    if (actor.hasRole(Role.DEVELOPER)) {
      return;
    }
    if (!actor.hasRole(Role.ADMIN)) {
      throw forbidden("role grant requires ADMIN or DEVELOPER");
    }
    if (role == Role.DEVELOPER) {
      throw forbidden("ADMIN cannot grant DEVELOPER");
    }
  }

  /**
   * ADMIN (총괄) may add admins and staff but never changes an account that already holds ADMIN or
   * DEVELOPER; only a DEVELOPER may.
   */
  static void checkTarget(Actor actor, Collection<Role> targetRoles) {
    if (actor.hasRole(Role.DEVELOPER)) {
      return;
    }
    if (targetRoles.contains(Role.ADMIN) || targetRoles.contains(Role.DEVELOPER)) {
      throw forbidden("ADMIN cannot change an ADMIN or DEVELOPER account");
    }
  }

  private static ProblemException forbidden(String detail) {
    return new ProblemException(HttpStatus.FORBIDDEN, ProblemException.AUTH_FORBIDDEN, detail);
  }
}
