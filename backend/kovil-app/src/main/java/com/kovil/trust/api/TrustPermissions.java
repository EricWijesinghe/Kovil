package com.kovil.trust.api;

/** Authority strings checked by @PreAuthorize; seeded in V63. */
public final class TrustPermissions {

  public static final String REPORT_WRITE = "trust:report:write";
  public static final String APPEAL_WRITE = "trust:appeal:write";
  public static final String COUNTER_WRITE = "trust:counter:write";
  public static final String REVIEW_READ = "trust:review:read";
  public static final String SANCTION_WRITE = "trust:sanction:write";

  private TrustPermissions() {}
}
