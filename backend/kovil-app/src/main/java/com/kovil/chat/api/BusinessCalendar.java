package com.kovil.chat.api;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Set;

/**
 * Working-time rules for response clocks: one open window per business day in {@code zone}.
 * Saturdays, Sundays and the listed holidays are not business days.
 */
public record BusinessCalendar(
    ZoneId zone, LocalTime open, LocalTime close, Set<LocalDate> holidays) {

  public BusinessCalendar {
    Objects.requireNonNull(zone, "zone");
    Objects.requireNonNull(open, "open");
    Objects.requireNonNull(close, "close");
    if (!open.isBefore(close)) {
      throw new IllegalArgumentException("open must be before close");
    }
    holidays = Set.copyOf(holidays);
  }

  public boolean isBusinessDay(LocalDate day) {
    DayOfWeek dow = day.getDayOfWeek();
    return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY && !holidays.contains(day);
  }
}
