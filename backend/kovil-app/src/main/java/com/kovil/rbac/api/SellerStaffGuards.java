package com.kovil.rbac.api;

import static com.kovil.shared.security.Permissions.SELLER_CS_WRITE;
import static com.kovil.shared.security.Permissions.SELLER_ORDERS_WRITE;
import static com.kovil.shared.security.Permissions.SELLER_PRODUCTS_WRITE;
import static com.kovil.shared.security.Permissions.SELLER_SETTLEMENT_READ;

/**
 * @PreAuthorize fragments that admit seller staff by staff permission (S-04). Seller routes combine
 * one with the owner's role authority, e.g. {@code "hasAuthority('seller:order:read') or " +
 * ORDERS}, and the handler then resolves the store through {@link SellerAccessGuard#actingSeller}.
 */
public final class SellerStaffGuards {

  private static final String ALLOWS = "@" + SellerAccessGuard.BEAN + ".allows(authentication, '";

  /** Orders, shipping, cancel requests and returns. */
  public static final String ORDERS = ALLOWS + SELLER_ORDERS_WRITE + "')";

  /** Products, prices, stock and product translations. */
  public static final String PRODUCTS = ALLOWS + SELLER_PRODUCTS_WRITE + "')";

  /** Buyer chat, product Q&amp;A answers and review replies. */
  public static final String CS = ALLOWS + SELLER_CS_WRITE + "')";

  /** Settlement statements, balance and payout history (read only). */
  public static final String SETTLEMENT = ALLOWS + SELLER_SETTLEMENT_READ + "')";

  private SellerStaffGuards() {}
}
