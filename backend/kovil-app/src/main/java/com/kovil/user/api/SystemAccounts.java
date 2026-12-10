package com.kovil.user.api;

import java.util.UUID;

/** Accounts the platform owns. They are never reactivated or unsuspended by admins. */
public final class SystemAccounts {

  /** The KOVIL operator account seeded by migration V10370. Not a login. */
  public static final UUID KOVIL_OPERATOR_PUBLIC_ID =
      UUID.fromString("c0ffee00-0000-4000-8000-000000000001");

  private SystemAccounts() {}
}
