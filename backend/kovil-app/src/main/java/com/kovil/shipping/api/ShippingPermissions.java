package com.kovil.shipping.api;

/** Authority strings checked by @PreAuthorize; seeded in V17 and V53. */
public final class ShippingPermissions {

  public static final String SHIPMENT_READ = "shipment:read";
  public static final String PURCHASE_CONFIRM = "order:confirm";

  private ShippingPermissions() {}
}
