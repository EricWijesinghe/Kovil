package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SellerSettlementQueriesTest {

  private final SellerSettlementQueries queries = new SellerSettlementQueries(null);

  @Test
  void rejectsReversedPeriod() {
    assertThatThrownBy(
            () ->
                queries.statement(
                    1L, LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 1), 10))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsPeriodLongerThanAYear() {
    assertThatThrownBy(
            () ->
                queries.statement(
                    1L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1), 10))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
