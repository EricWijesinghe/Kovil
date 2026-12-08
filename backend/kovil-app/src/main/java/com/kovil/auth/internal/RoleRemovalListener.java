package com.kovil.auth.internal;

import com.kovil.rbac.UserRoleRemoved;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * A removed role ends the user's sessions so the next refresh mints a JWT with the new roles.
 * Residual window: an access JWT already issued keeps its old roles until it expires (15 min).
 * Permission grants are cached per role in RolePermissionService, so no eviction is needed here.
 */
@Component
class RoleRemovalListener {

  private final RefreshTokenService refreshTokens;

  RoleRemovalListener(RefreshTokenService refreshTokens) {
    this.refreshTokens = refreshTokens;
  }

  @EventListener
  void on(UserRoleRemoved event) {
    refreshTokens.revokeAllForUser(event.userId());
  }
}
