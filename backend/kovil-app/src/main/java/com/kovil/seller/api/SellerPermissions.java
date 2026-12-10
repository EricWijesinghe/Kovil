package com.kovil.seller.api;

/** Authority strings checked by @PreAuthorize; seeded by rbac (V8 permission table). */
public final class SellerPermissions {

  public static final String PROFILE_READ = "seller:profile:read";
  public static final String KYC_READ = "seller:kyc:read";
  public static final String KYC_REVIEW = "seller:kyc:review";
  public static final String WITHDRAWAL_REQUEST = "seller:withdrawal:request";
  public static final String STORE_READ = "seller:store:read";
  public static final String STORE_MANAGE = "seller:store:manage";
  public static final String NOTICE_READ = "seller:notice:read";
  public static final String NOTICE_WRITE = "seller:notice:write";

  private SellerPermissions() {}
}
