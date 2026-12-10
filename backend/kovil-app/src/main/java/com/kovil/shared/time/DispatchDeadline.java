package com.kovil.shared.time;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Ship-by instant for a paid order: the same KST time of day, {@link #BUSINESS_DAYS} weekdays
 * later. Shared so order and seller metrics read one rule. shortcut: weekends only, no KR
 * public-holiday calendar; upgrade by skipping listed holidays.
 */
public final class DispatchDeadline {

  public static final int BUSINESS_DAYS = 2;

  private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Seoul");

  private DispatchDeadline() {}

  public static Instant of(Instant paidAt) {
    var paid = paidAt.atZone(BUSINESS_ZONE);
    LocalDate day = paid.toLocalDate();
    for (int added = 0; added < BUSINESS_DAYS; ) {
      day = day.plusDays(1);
      if (!isWeekend(day)) {
        added++;
      }
    }
    return day.atTime(paid.toLocalTime()).atZone(BUSINESS_ZONE).toInstant();
  }

  private static boolean isWeekend(LocalDate day) {
    return day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY;
  }
}
