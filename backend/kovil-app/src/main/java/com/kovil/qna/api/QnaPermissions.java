package com.kovil.qna.api;

/** Authority strings checked by @PreAuthorize; seeded by V48__product_qna.sql. */
public final class QnaPermissions {

  public static final String WRITE = "qna:write";
  public static final String MODERATE = "qna:moderate";
  public static final String SELLER_ANSWER = "seller:qna:answer";

  private QnaPermissions() {}
}
