package com.kovil.telecom.api;

/** Authority strings checked by @PreAuthorize; seeded by V71__telecom_partner_listings.sql. */
public final class TelecomPermissions {

  public static final String USE = "telecom:use";
  public static final String PARTNER_READ = "telecom:partner:read";
  public static final String PARTNER_WRITE = "telecom:partner:write";

  private TelecomPermissions() {}
}
