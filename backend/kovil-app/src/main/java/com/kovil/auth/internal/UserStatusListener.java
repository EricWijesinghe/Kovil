package com.kovil.auth.internal;

import com.kovil.user.api.UserStatus;
import com.kovil.user.api.UserStatusChanged;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Locking or deleting an account ends every session it has. Access tokens expire within 15 min. */
@Component
class UserStatusListener {

  private final RefreshTokenService refreshTokens;

  UserStatusListener(RefreshTokenService refreshTokens) {
    this.refreshTokens = refreshTokens;
  }

  @EventListener
  void on(UserStatusChanged event) {
    if (event.status() != UserStatus.ACTIVE) {
      refreshTokens.revokeAllForUser(event.userId());
    }
  }
}
