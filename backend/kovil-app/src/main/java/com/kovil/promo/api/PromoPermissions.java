package com.kovil.promo.api;

/** Authority strings checked by @PreAuthorize; seeded by V32__promo.sql. */
public final class PromoPermissions {

  public static final String PROMO_MANAGE = "promo:manage";
  public static final String PROMO_READ = "promo:read";
  public static final String PROMO_USE = "promo:use";

  private PromoPermissions() {}
}
