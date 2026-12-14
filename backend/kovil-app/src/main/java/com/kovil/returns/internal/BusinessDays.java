package com.kovil.returns.internal;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Business-day arithmetic for the Kovil help escalation timer and the 3-business-day auto refund.
 * Pure: callers pass the instant in.
 */
final class BusinessDays {

  static final int HELP_ESCALATION_DAYS = 10;

  /** BR-30 / 전자상거래법 제18조: refund within 3 business days of the item arriving back. */
  static final int AUTO_REFUND_BUSINESS_DAYS = 3;

  /**
   * Korean public holidays incl. substitute days, 2026-2027. shortcut: a fixed table, extend it
   * yearly (or set kovil.returns.extra-holidays) until a holiday calendar service exists.
   */
  static final Set<LocalDate> KR_PUBLIC_HOLIDAYS =
      Set.of(
          LocalDate.of(2026, 1, 1),
          LocalDate.of(2026, 2, 16),
          LocalDate.of(2026, 2, 17),
          LocalDate.of(2026, 2, 18),
          LocalDate.of(2026, 3, 2),
          LocalDate.of(2026, 5, 5),
          LocalDate.of(2026, 5, 25),
          LocalDate.of(2026, 6, 3),
          LocalDate.of(2026, 8, 17),
          LocalDate.of(2026, 9, 24),
          LocalDate.of(2026, 9, 25),
          LocalDate.of(2026, 9, 28),
          LocalDate.of(2026, 10, 5),
          LocalDate.of(2026, 10, 9),
          LocalDate.of(2026, 12, 25),
          LocalDate.of(2027, 1, 1),
          LocalDate.of(2027, 2, 8),
          LocalDate.of(2027, 2, 9),
          LocalDate.of(2027, 3, 1),
          LocalDate.of(2027, 5, 5),
          LocalDate.of(2027, 5, 13),
          LocalDate.of(2027, 8, 16),
          LocalDate.of(2027, 9, 14),
          LocalDate.of(2027, 9, 15),
          LocalDate.of(2027, 9, 16),
          LocalDate.of(2027, 10, 4),
          LocalDate.of(2027, 10, 11),
          LocalDate.of(2027, 12, 27));

  // shortcut: no KR holidays loaded, upgrade to a holiday calendar before launch
  static final Set<LocalDate> NO_HOLIDAYS = Set.of();
  static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private BusinessDays() {}

  /** The day after {@code from} is business day 1. Weekends and holidays do not count. */
  static LocalDate addBusinessDays(LocalDate from, int days, Set<LocalDate> holidays) {
    LocalDate day = from;
    int remaining = days;
    while (remaining > 0) {
      day = day.plusDays(1);
      if (isBusinessDay(day, holidays)) {
        remaining--;
      }
    }
    return day;
  }

  static boolean isBusinessDay(LocalDate day, Set<LocalDate> holidays) {
    DayOfWeek dow = day.getDayOfWeek();
    return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY && !holidays.contains(day);
  }

  /** Start of the KST day that is 10 business days after the help request. */
  static Instant helpEscalationDue(Instant helpRequestedAt, Set<LocalDate> holidays) {
    LocalDate start = helpRequestedAt.atZone(KST).toLocalDate();
    return addBusinessDays(start, HELP_ESCALATION_DAYS, holidays).atStartOfDay(KST).toInstant();
  }

  /**
   * When the auto refund becomes due: the start of the KST day after the third business day that
   * follows arrival, so the seller keeps all three business days to inspect.
   */
  static Instant autoRefundDueAt(Instant arrivedAt, Set<LocalDate> holidays) {
    LocalDate arrived = arrivedAt.atZone(KST).toLocalDate();
    LocalDate lastDay = addBusinessDays(arrived, AUTO_REFUND_BUSINESS_DAYS, holidays);
    return lastDay.plusDays(1).atStartOfDay(KST).toInstant();
  }

  static boolean autoRefundDue(Instant arrivedAt, Instant now, Set<LocalDate> holidays) {
    return !now.isBefore(autoRefundDueAt(arrivedAt, holidays));
  }

  /** The built-in calendar plus extra ISO dates from config. A malformed date fails startup. */
  static Set<LocalDate> holidays(String extraCsv) {
    Set<LocalDate> all = new HashSet<>(KR_PUBLIC_HOLIDAYS);
    if (extraCsv != null && !extraCsv.isBlank()) {
      try {
        Arrays.stream(extraCsv.split(","))
            .map(String::trim)
            .filter(d -> !d.isEmpty())
            .map(LocalDate::parse)
            .forEach(all::add);
      } catch (DateTimeParseException ex) {
        throw new IllegalArgumentException("kovil.returns.extra-holidays: " + ex.getParsedString());
      }
    }
    return Set.copyOf(all);
  }
}
