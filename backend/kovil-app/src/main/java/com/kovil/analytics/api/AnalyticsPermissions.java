package com.kovil.analytics.api;

/** Permission codes for analytics endpoints. Mirrors V35 seed rows. */
public final class AnalyticsPermissions {

  public static final String FUNNEL_READ = "analytics:read";
  public static final String SELLER_READ = "seller:analytics:read";

  /** Translation review CSV export and upload. Mirrors V3035 seed rows. */
  public static final String I18N_REVIEW_WRITE = "translation:review:write";

  private AnalyticsPermissions() {}
}
