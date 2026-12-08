package com.kovil.settlement.internal;

import java.time.Clock;
import java.time.LocalDate;

/** Inclusive Seoul-day period for statements. Missing ends default to today and 29 days back. */
public record StatementPeriod(LocalDate from, LocalDate to) {

  static final int DEFAULT_PERIOD_DAYS = 30;

  public static StatementPeriod resolve(LocalDate from, LocalDate to, Clock clock) {
    LocalDate end = to != null ? to : LocalDate.now(clock.withZone(SellerSettlementQueries.SEOUL));
    LocalDate start = from != null ? from : end.minusDays(DEFAULT_PERIOD_DAYS - 1L);
    return new StatementPeriod(start, end);
  }
}
