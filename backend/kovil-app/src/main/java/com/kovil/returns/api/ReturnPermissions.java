package com.kovil.returns.api;

/** Authority strings checked by @PreAuthorize; seeded in V16. */
public final class ReturnPermissions {

  public static final String REQUEST = "return:request";
  public static final String READ = "return:read";
  public static final String SELLER_READ = "seller:return:read";
  public static final String SELLER_WRITE = "seller:return:write";
  public static final String ADMIN_READ = "admin:return:read";
  public static final String MEDIATE = "admin:return:mediate";

  /** Finance approval of discretionary refunds; the finance bundle (V93) is exactly this grant. */
  public static final String DISCRETIONARY_APPROVE = "finance:access";

  private ReturnPermissions() {}
}
