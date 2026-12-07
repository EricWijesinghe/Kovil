package com.kovil.analytics.internal;

import com.kovil.shared.web.ApiException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.http.HttpStatus;

/**
 * Inclusive Seoul-day window for KPI reads. Defaults to the last 30 days; spans cap at 366 days.
 */
record DateRange(LocalDate from, LocalDate to) {

  static final int DEFAULT_DAYS = 30;
  static final long MAX_SPAN_DAYS = 366;
  static final String INVALID = "ANALYTICS_INVALID_RANGE";

  DateRange {
    if (from.isAfter(to)) {
      throw invalid("from must not be after to");
    }
    if (ChronoUnit.DAYS.between(from, to) >= MAX_SPAN_DAYS) {
      throw invalid("range exceeds " + MAX_SPAN_DAYS + " days");
    }
  }

  static DateRange resolve(LocalDate from, LocalDate to, LocalDate today) {
    if (from == null && to == null) {
      return new DateRange(today.minusDays(DEFAULT_DAYS - 1L), today);
    }
    if (from == null || to == null) {
      throw invalid("from and to must be given together");
    }
    return new DateRange(from, to);
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, INVALID, detail);
  }
}
