package com.kovil.loyalty.api;

/**
 * Authority strings checked by @PreAuthorize; seeded by V33__points_loyalty.sql and
 * V10180__points_admin.sql.
 */
public final class LoyaltyPermissions {

  public static final String READ = "points:read";
  public static final String CHECKIN = "points:checkin";
  public static final String ADMIN = "points:admin";

  private LoyaltyPermissions() {}
}
