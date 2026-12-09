package com.kovil.loyalty.api;

/** Authority strings checked by @PreAuthorize; seeded by V33__points_loyalty.sql. */
public final class LoyaltyPermissions {

  public static final String READ = "points:read";
  public static final String CHECKIN = "points:checkin";
  public static final String ADMIN_READ = "points:admin:read";
  public static final String ADMIN_WRITE = "points:admin:write";

  private LoyaltyPermissions() {}
}
