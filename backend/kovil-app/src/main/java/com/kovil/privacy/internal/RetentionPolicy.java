package com.kovil.privacy.internal;

import java.time.Instant;
import java.time.ZoneId;

/** Retention arithmetic in Korean local time, so month boundaries match statute counting. */
final class RetentionPolicy {

  static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  private RetentionPolicy() {}

  static Instant purgeAfter(Instant deletedAt, int retainMonths) {
    return deletedAt.atZone(SEOUL).plusMonths(retainMonths).toInstant();
  }
}
