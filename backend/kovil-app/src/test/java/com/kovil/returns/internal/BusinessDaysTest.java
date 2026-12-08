package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BusinessDaysTest {

  private static final Set<LocalDate> NO_HOLIDAYS = Set.of();

  @Test
  void skipsWeekendsWhenAddingDays() {
    // Fri 2027-03-05 + 1 business day = Mon 2027-03-08.
    assertThat(BusinessDays.addBusinessDays(LocalDate.of(2027, 3, 5), 1, NO_HOLIDAYS))
        .isEqualTo(LocalDate.of(2027, 3, 8));
  }

  @Test
  void tenBusinessDaysFromMondayLandsOnNextMonday() {
    // Mon 2027-03-01 + 10 business days = Mon 2027-03-15.
    assertThat(BusinessDays.addBusinessDays(LocalDate.of(2027, 3, 1), 10, NO_HOLIDAYS))
        .isEqualTo(LocalDate.of(2027, 3, 15));
  }

  @Test
  void holidaysAreSkipped() {
    Set<LocalDate> holidays = Set.of(LocalDate.of(2027, 3, 2));
    assertThat(BusinessDays.addBusinessDays(LocalDate.of(2027, 3, 1), 1, holidays))
        .isEqualTo(LocalDate.of(2027, 3, 3));
  }

  @Test
  void escalationDueIsKstMidnightAfterTenBusinessDays() {
    // Fri 2027-03-05 23:30 KST: day 1 Mon 8 ... day 10 Fri 19, due at Fri 19 00:00 KST.
    Instant requested = Instant.parse("2027-03-05T14:30:00Z");
    assertThat(BusinessDays.helpEscalationDue(requested, NO_HOLIDAYS))
        .isEqualTo(Instant.parse("2027-03-18T15:00:00Z"));
  }
}
