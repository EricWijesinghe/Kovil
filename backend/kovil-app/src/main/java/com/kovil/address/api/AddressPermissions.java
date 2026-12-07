package com.kovil.address.api;

/** Authority strings checked by @PreAuthorize; seeded by V22__address.sql. */
public final class AddressPermissions {

  public static final String SEARCH = "address:search";
  public static final String MANAGE = "address:manage";

  private AddressPermissions() {}
}
