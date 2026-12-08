package com.kovil.rbac.api;

import com.kovil.rbac.SellerAccess;
import org.springframework.stereotype.Component;

/**
 * Seller permission check for other modules. Resolves through SellerAccess; never trusts JWT roles.
 */
@Component
public class SellerAccessGuard {

  private final SellerAccess access;

  SellerAccessGuard(SellerAccess access) {
    this.access = access;
  }

  /** Returns the seller user id when the caller holds the permission; otherwise 403. */
  public long requireSeller(long userId, String permission) {
    return access.requireSeller(userId, permission);
  }
}
