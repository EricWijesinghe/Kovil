package com.kovil.returns.internal;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;

/**
 * Business-day arithmetic for the Kovil help escalation timer. Pure: callers pass the instant in.
 */
final class BusinessDays {

  static final int HELP_ESCALATION_DAYS = 10;
  static final int AUTO_REFUND_BUSINESS_DAYS = 3;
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

  /** Auto refund is due from the start of the KST day 3 business days after receipt. */
  static boolean autoRefundDue(Instant receivedAt, Instant now, Set<LocalDate> holidays) {
    LocalDate start = receivedAt.atZone(KST).toLocalDate();
    LocalDate due = addBusinessDays(start, AUTO_REFUND_BUSINESS_DAYS, holidays);
    return !now.isBefore(due.atStartOfDay(KST).toInstant());
  }
}
