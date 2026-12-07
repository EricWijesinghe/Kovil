package com.kovil.shared.security;

/** Permission codes (domain:action[:scope]). Mirrors the DB {@code permission} table. */
public final class Permissions {

  public static final String ROLE_GRANT = "role:grant";
  public static final String AUDIT_READ = "audit:read";
  public static final String SETTING_READ = "setting:read";
  public static final String SETTING_WRITE = "setting:write";
  public static final String SETTING_CRITICAL_WRITE = "setting:critical:write";
  public static final String FLAG_READ = "flag:read";
  public static final String FLAG_WRITE = "flag:write";

  private Permissions() {}
}
