package com.kovil.rbac;

import static com.kovil.shared.security.Permissions.SELLER_CS_WRITE;
import static com.kovil.shared.security.Permissions.SELLER_ORDERS_WRITE;
import static com.kovil.shared.security.Permissions.SELLER_PRODUCTS_WRITE;
import static com.kovil.shared.security.Permissions.SELLER_SETTLEMENT_READ;
import static com.kovil.shared.security.Permissions.SELLER_STAFF_MANAGE;

import com.kovil.shared.error.ProblemException;
import java.util.Set;
import org.springframework.http.HttpStatus;

/**
 * Seller staff roles and their permission grants (S-04). The seller owner acts as REPRESENTATIVE.
 * Settlement and staff management are representative-only.
 */
public enum SellerStaffRole {
  REPRESENTATIVE(
      Set.of(
          SELLER_PRODUCTS_WRITE,
          SELLER_ORDERS_WRITE,
          SELLER_CS_WRITE,
          SELLER_SETTLEMENT_READ,
          SELLER_STAFF_MANAGE)),
  PRODUCTS(Set.of(SELLER_PRODUCTS_WRITE)),
  ORDERS_CS(Set.of(SELLER_ORDERS_WRITE, SELLER_CS_WRITE));

  private final Set<String> permissions;

  SellerStaffRole(Set<String> permissions) {
    this.permissions = permissions;
  }

  public Set<String> permissions() {
    return permissions;
  }

  /** Request parsing: an unknown or missing role is a 400, not a 500. */
  public static SellerStaffRole parse(String role) {
    try {
      return valueOf(role);
    } catch (IllegalArgumentException | NullPointerException e) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "unknown staff role");
    }
  }
}
