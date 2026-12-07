package com.kovil.cart.api;

/** Authority strings checked by @PreAuthorize; seeded by V10__cart_inventory.sql. */
public final class CartPermissions {

  public static final String CART_WRITE = "cart:write";

  private CartPermissions() {}
}
