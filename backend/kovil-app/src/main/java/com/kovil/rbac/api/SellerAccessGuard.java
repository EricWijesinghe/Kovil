package com.kovil.rbac.api;

import com.kovil.rbac.SellerAccess;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Seller permission check for other modules. Resolves through SellerAccess; never trusts JWT roles
 * for staff. Registered as {@value #BEAN} so @PreAuthorize can call {@link #allows}.
 */
@Component(SellerAccessGuard.BEAN)
public class SellerAccessGuard {

  /** Bean name used by the {@link SellerStaffGuards} expressions. */
  public static final String BEAN = "sellerAccessGuard";

  private final SellerAccess access;

  public SellerAccessGuard(SellerAccess access) {
    this.access = access;
  }

  /** Returns the seller user id when the caller holds the permission; otherwise 403. */
  public long requireSeller(long userId, String permission) {
    return access.requireSeller(userId, permission);
  }

  /**
   * @PreAuthorize check: true when the caller is an approved seller owner, or seller staff whose
   * staff role grants the permission. Never throws; an anonymous or non-numeric principal is false.
   */
  public boolean allows(Authentication authentication, String permission) {
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) {
      return false;
    }
    long userId;
    try {
      userId = Long.parseLong(authentication.getName());
    } catch (NumberFormatException e) {
      return false;
    }
    return access.resolve(userId).map(a -> a.permissions().contains(permission)).orElse(false);
  }

  /**
   * The seller id a seller-route call acts for. A SELLER-role caller acts for its own store (the
   * owner path, unchanged); anyone else must be staff whose role grants the permission, and acts
   * for the store that employs them. Otherwise 403. Never use a client-supplied seller id.
   */
  public long actingSeller(Authentication authentication, String permission) {
    Actor actor = Actor.from(authentication);
    if (actor.hasRole(Role.SELLER)) {
      return actor.userId();
    }
    return access.requireSeller(actor.userId(), permission);
  }
}
