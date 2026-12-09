package com.kovil.payment.internal;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Weekdays elapsed between two instants, counted in Asia/Seoul. The start day is not counted; the
 * end day is. shortcut: Korean public holidays are not excluded; add a holiday calendar when a rule
 * needs an exact legal date.
 */
final class BusinessDays {

  static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private BusinessDays() {}

  static int between(Instant from, Instant to) {
    LocalDate start = from.atZone(KST).toLocalDate();
    LocalDate end = to.atZone(KST).toLocalDate();
    if (!end.isAfter(start)) {
      return 0;
    }
    return (int)
        start
            .plusDays(1)
            .datesUntil(end.plusDays(1))
            .filter(
                d -> d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY)
            .count();
  }
}
