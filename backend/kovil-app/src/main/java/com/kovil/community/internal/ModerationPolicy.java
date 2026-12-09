package com.kovil.community.internal;

import java.time.Duration;
import java.time.Instant;

/** Report threshold that hides a post from the feed until staff review it (#224). */
final class ModerationPolicy {

  static final int AUTO_HIDE_REPORTS = 3;

  /** Length of a POSTING_RESTRICTED sanction (A-13). */
  static final Duration POSTING_RESTRICTION = Duration.ofDays(7);

  private ModerationPolicy() {}

  static boolean shouldAutoHide(long reportCount) {
    return reportCount >= AUTO_HIDE_REPORTS;
  }

  static Instant postingRestrictionEnd(Instant now) {
    return now.plus(POSTING_RESTRICTION);
  }
}
