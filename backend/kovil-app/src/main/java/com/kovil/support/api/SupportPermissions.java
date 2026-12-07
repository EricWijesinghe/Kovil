package com.kovil.support.api;

/** Authority strings checked by @PreAuthorize; seeded in V52. */
public final class SupportPermissions {

  public static final String TICKET_READ = "support:ticket:read";
  public static final String TICKET_WRITE = "support:ticket:write";
  public static final String ADMIN_READ = "admin:support:read";
  public static final String ADMIN_WRITE = "admin:support:write";

  private SupportPermissions() {}
}
