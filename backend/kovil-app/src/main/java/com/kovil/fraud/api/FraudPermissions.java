package com.kovil.fraud.api;

/** Permission codes for fraud and ops endpoints. Mirrors V61 seed rows. */
public final class FraudPermissions {

  public static final String ASSESS = "fraud:assess";
  public static final String REVIEW_READ = "fraud:review:read";
  public static final String REVIEW_WRITE = "fraud:review:write";
  public static final String OPS_BRIEF_READ = "ops:brief:read";

  private FraudPermissions() {}
}
