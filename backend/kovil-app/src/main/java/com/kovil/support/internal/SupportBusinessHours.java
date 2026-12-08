package com.kovil.support.internal;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Business-hours clock for the staff queue overdue flag. Asia/Seoul, Mon-Fri 09:00-18:00.
 * shortcut: no public holidays, add a holiday calendar before launch.
 */
final class SupportBusinessHours {

  static final long OVERDUE_MINUTES = 24 * 60L;

  private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  private static final LocalTime OPEN = LocalTime.of(9, 0);
  private static final LocalTime CLOSE = LocalTime.of(18, 0);

  private SupportBusinessHours() {}

  static boolean overdue(Instant createdAt, Instant now) {
    return businessMinutesBetween(createdAt, now) >= OVERDUE_MINUTES;
  }

  /** Stops once the threshold is reached, so the day loop stays short for old tickets. */
  static long businessMinutesBetween(Instant from, Instant to) {
    if (!to.isAfter(from)) {
      return 0;
    }
    ZonedDateTime start = from.atZone(ZONE);
    ZonedDateTime end = to.atZone(ZONE);
    long total = 0;
    LocalDate day = start.toLocalDate();
    while (!day.isAfter(end.toLocalDate()) && total < OVERDUE_MINUTES) {
      total += openMinutesOn(day, start, end);
      day = day.plusDays(1);
    }
    return total;
  }

  private static long openMinutesOn(LocalDate day, ZonedDateTime start, ZonedDateTime end) {
    DayOfWeek dow = day.getDayOfWeek();
    if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
      return 0;
    }
    ZonedDateTime open = day.atTime(OPEN).atZone(ZONE);
    ZonedDateTime close = day.atTime(CLOSE).atZone(ZONE);
    ZonedDateTime from = open.isAfter(start) ? open : start;
    ZonedDateTime until = close.isBefore(end) ? close : end;
    return until.isAfter(from) ? Duration.between(from, until).toMinutes() : 0;
  }
}
