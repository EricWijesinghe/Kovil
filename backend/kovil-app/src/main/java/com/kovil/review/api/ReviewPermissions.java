package com.kovil.review.api;

/** Authority strings checked by @PreAuthorize; seeded by V18__reviews.sql. */
public final class ReviewPermissions {

  public static final String WRITE = "review:write";
  public static final String MODERATE = "review:moderate";
  public static final String SELLER_REPLY = "seller:review:reply";

  private ReviewPermissions() {}
}
