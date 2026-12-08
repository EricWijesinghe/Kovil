package com.kovil.chat.api;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;

/**
 * Pure business-hour arithmetic shared by chat reply clocks. No clock, no I/O: the caller passes
 * the start instant, so results are deterministic and unit-testable. DST is not modelled.
 */
public final class BusinessHours {

  private static final long MINUTES_PER_HOUR = 60L;

  private BusinessHours() {}

  /** The instant that lies {@code hours} business hours after {@code start}. */
  public static Instant addBusinessHours(Instant start, long hours, BusinessCalendar calendar) {
    if (hours < 0) {
      throw new IllegalArgumentException("hours must not be negative");
    }
    ZonedDateTime cursor = openAtOrAfter(start.atZone(calendar.zone()), calendar);
    long remainingMinutes = hours * MINUTES_PER_HOUR;
    while (true) {
      ZonedDateTime close = closeOf(cursor.toLocalDate(), calendar);
      long availableMinutes = Duration.between(cursor, close).toMinutes();
      if (remainingMinutes <= availableMinutes) {
        return cursor.plusMinutes(remainingMinutes).toInstant();
      }
      remainingMinutes -= availableMinutes;
      cursor = nextOpening(cursor.toLocalDate().plusDays(1), calendar);
    }
  }

  /** Moves a time that falls outside working hours forward to the next opening. */
  private static ZonedDateTime openAtOrAfter(ZonedDateTime time, BusinessCalendar calendar) {
    LocalDate day = time.toLocalDate();
    if (!calendar.isBusinessDay(day) || !time.isBefore(closeOf(day, calendar))) {
      return nextOpening(day.plusDays(1), calendar);
    }
    ZonedDateTime opening = openOf(day, calendar);
    return time.isBefore(opening) ? opening : time;
  }

  private static ZonedDateTime nextOpening(LocalDate from, BusinessCalendar calendar) {
    LocalDate day = from;
    while (!calendar.isBusinessDay(day)) {
      day = day.plusDays(1);
    }
    return openOf(day, calendar);
  }

  private static ZonedDateTime openOf(LocalDate day, BusinessCalendar calendar) {
    return day.atTime(calendar.open()).atZone(calendar.zone());
  }

  private static ZonedDateTime closeOf(LocalDate day, BusinessCalendar calendar) {
    return day.atTime(calendar.close()).atZone(calendar.zone());
  }
}
