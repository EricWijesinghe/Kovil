package com.kovil.privacy.api;

/** Permission codes for privacy endpoints. Mirrors V64 seed rows. */
public final class PrivacyPermissions {

  public static final String POLICY_WRITE = "privacy:policy:write";
  public static final String TRANSFER_READ = "privacy:transfer:read";
  public static final String TRANSFER_WRITE = "privacy:transfer:write";
  public static final String RETENTION_READ = "privacy:retention:read";

  private PrivacyPermissions() {}
}
