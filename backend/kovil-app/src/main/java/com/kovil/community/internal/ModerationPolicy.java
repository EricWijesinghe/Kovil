package com.kovil.community.internal;

/** Report threshold that hides a post from the feed until staff review it (#224). */
final class ModerationPolicy {

  static final int AUTO_HIDE_REPORTS = 3;

  private ModerationPolicy() {}

  static boolean shouldAutoHide(long reportCount) {
    return reportCount >= AUTO_HIDE_REPORTS;
  }
}
