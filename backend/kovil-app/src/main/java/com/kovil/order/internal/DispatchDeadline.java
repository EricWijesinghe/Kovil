package com.kovil.order.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Dispatch deadline: 2 business days after payment (service plan, shipping rule). */
final class DispatchDeadline {

  static final int BUSINESS_DAYS = 2;
  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

  private DispatchDeadline() {}

  /** Null-safe: unpaid groups have no deadline. */
  static Instant dueAt(Instant paidAt) {
    if (paidAt == null) {
      return null;
    }
    // shortcut: public holidays are not skipped, only weekends; add a holiday calendar when ops
    // needs it.
    ZonedDateTime paid = paidAt.atZone(ZONE);
    LocalDate day = paid.toLocalDate();
    int added = 0;
    while (added < BUSINESS_DAYS) {
      day = day.plusDays(1);
      if (day.getDayOfWeek().getValue() <= 5) {
        added++;
      }
    }
    return day.atTime(paid.toLocalTime()).atZone(ZONE).toInstant();
  }
}
