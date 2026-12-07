package com.kovil.timedeal.api;

/** Authority strings checked by @PreAuthorize; seeded by V50__time_deals.sql. */
public final class TimeDealPermissions {

  public static final String DEAL_MANAGE = "deal:manage";
  public static final String DEAL_READ = "deal:read";

  private TimeDealPermissions() {}
}
