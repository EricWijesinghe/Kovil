package com.kovil.auth.internal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.kovil.rbac.UserRoleRemoved;
import org.junit.jupiter.api.Test;

class RoleRemovalListenerTest {

  @Test
  void removedRoleRevokesEveryRefreshFamilyOfTheUser() {
    RefreshTokenService refreshTokens = mock(RefreshTokenService.class);

    new RoleRemovalListener(refreshTokens).on(new UserRoleRemoved(42L));

    verify(refreshTokens).revokeAllForUser(42L);
    verifyNoMoreInteractions(refreshTokens);
  }
}
