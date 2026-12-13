package com.kovil.order.api;

/** Authority strings checked by @PreAuthorize; seeded by V11__orders.sql. */
public final class OrderPermissions {

  public static final String ORDER_PLACE = "order:place";
  public static final String ORDER_READ = "order:read";
  public static final String SELLER_ORDER_READ = "seller:order:read";
  public static final String SELLER_ORDER_WRITE = "seller:order:write";

  /** Staff: release a delivered-without-pickup hold (BR-22); seeded by V10491. */
  public static final String ORDER_HOLD_RELEASE = "order:hold:release";

  private OrderPermissions() {}
}
