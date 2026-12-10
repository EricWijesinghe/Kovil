package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class BusinessDaysTest {

  private static java.time.Instant kst(String date) {
    return LocalDate.parse(date).atStartOfDay(BusinessDays.KST).toInstant();
  }

  @Test
  void fridayToNextFridayIsFiveBusinessDays() {
    // 2026-12-04 is a Friday, 2026-12-11 the following Friday.
    assertThat(BusinessDays.between(kst("2026-12-04"), kst("2026-12-11"))).isEqualTo(5);
  }

  @Test
  void twoWeeksIsTenBusinessDays() {
    assertThat(BusinessDays.between(kst("2026-12-07"), kst("2026-12-21"))).isEqualTo(10);
  }

  @Test
  void weekendOnlyGapCountsNothing() {
    // Saturday to Sunday: nothing between them counts.
    assertThat(BusinessDays.between(kst("2026-12-05"), kst("2026-12-06"))).isZero();
  }

  @Test
  void sameOrEarlierDayIsZero() {
    assertThat(BusinessDays.between(kst("2026-12-09"), kst("2026-12-09"))).isZero();
    assertThat(BusinessDays.between(kst("2026-12-09"), kst("2026-12-01"))).isZero();
  }
}
