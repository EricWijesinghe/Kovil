package com.kovil.rbac;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.when;

import java.util.Optional;

/**
 * Stubs a mocked {@link SellerAccess} for controller tests: {@code resolve} answers per user and
 * {@code requireSeller} runs its real logic on top, so the real SellerAccessGuard sees what
 * production would.
 */
public final class SellerAccessStubs {

  private SellerAccessStubs() {}

  /** The user is staff of {@code storeId} with the given staff role. */
  public static void staff(SellerAccess access, long userId, long storeId, SellerStaffRole role) {
    when(access.resolve(userId))
        .thenReturn(Optional.of(new SellerAccess.Access(storeId, role.name(), role.permissions())));
    realRequire(access);
  }

  /** The user has no seller membership at all (a plain customer). */
  public static void none(SellerAccess access, long userId) {
    when(access.resolve(userId)).thenReturn(Optional.empty());
    realRequire(access);
  }

  private static void realRequire(SellerAccess access) {
    doCallRealMethod().when(access).requireSeller(anyLong(), anyString());
  }
}
