package com.kovil.recent.api;

/** Authority strings checked by @PreAuthorize; seeded by V47__recently_viewed.sql. */
public final class RecentPermissions {

  public static final String RECENT_READ = "recent:read";
  public static final String RECENT_WRITE = "recent:write";

  private RecentPermissions() {}
}
