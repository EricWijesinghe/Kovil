package com.kovil.rbac;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import org.springframework.http.HttpStatus;

/** ADR-012 rules for granting or revoking a role. Pure, no I/O. */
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
    if (role == Role.ADMIN || role == Role.DEVELOPER) {
      throw forbidden("ADMIN cannot grant ADMIN or DEVELOPER");
    }
  }

  private static ProblemException forbidden(String detail) {
    return new ProblemException(HttpStatus.FORBIDDEN, ProblemException.AUTH_FORBIDDEN, detail);
  }
}
