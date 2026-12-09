package com.kovil.payment.internal;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Counts business days between two instants. shortcut: Monday to Friday only, no public holidays.
 */
final class BusinessDays {

  private BusinessDays() {}

  /**
   * Weekdays after the day of {@code from} up to and including the day of {@code to}, in {@code
   * zone}.
   */
  static long elapsed(Instant from, Instant to, ZoneId zone) {
    LocalDate end = to.atZone(zone).toLocalDate();
    long count = 0;
    for (LocalDate day = from.atZone(zone).toLocalDate().plusDays(1);
        !day.isAfter(end);
        day = day.plusDays(1)) {
      DayOfWeek dow = day.getDayOfWeek();
      if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
        count++;
      }
    }
    return count;
  }
}
