package com.kovil.loyalty.api;

/** Authority strings checked by @PreAuthorize; seeded by V33__points_loyalty.sql. */
public final class LoyaltyPermissions {

  public static final String READ = "points:read";
  public static final String CHECKIN = "points:checkin";

  private LoyaltyPermissions() {}
}
