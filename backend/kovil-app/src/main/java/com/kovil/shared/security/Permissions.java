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
  public static final String PII_REVEAL = "support:pii:reveal";

  /** Staff support: search users and open the support view (seeded for STAFF). */
  public static final String ADMIN_SUPPORT_READ = "admin:support:read";

  public static final String SELLER_PRODUCTS_WRITE = "seller:products:write";
  public static final String SELLER_ORDERS_WRITE = "seller:orders:write";
  public static final String SELLER_CS_WRITE = "seller:cs:write";
  public static final String SELLER_SETTLEMENT_READ = "seller:settlement:read";
  public static final String SELLER_STAFF_MANAGE = "seller:staff:manage";

  private Permissions() {}
}
