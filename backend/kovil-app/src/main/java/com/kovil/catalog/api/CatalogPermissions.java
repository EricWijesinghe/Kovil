package com.kovil.catalog.api;

/** Authority strings checked by @PreAuthorize; seeded by rbac (V8 permission table). */
public final class CatalogPermissions {

  public static final String PRODUCT_WRITE = "seller:product:write";
  public static final String PRODUCT_REVIEW = "product:review";

  private CatalogPermissions() {}
}
