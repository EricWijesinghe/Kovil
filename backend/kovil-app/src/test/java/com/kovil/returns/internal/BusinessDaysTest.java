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

  @Test
  void autoRefundFiresAtTheStartOfTheThirdBusinessDay() {
    // Received Mon 2027-03-01 10:00 KST: business days Tue, Wed, Thu, so due Thu 00:00 KST.
    Instant received = Instant.parse("2027-03-01T01:00:00Z");
    assertThat(
            BusinessDays.autoRefundDue(
                received, Instant.parse("2027-03-03T14:59:59Z"), NO_HOLIDAYS)) // Wed 23:59 KST
        .isFalse();
    assertThat(
            BusinessDays.autoRefundDue(
                received, Instant.parse("2027-03-03T15:00:00Z"), NO_HOLIDAYS)) // Thu 00:00 KST
        .isTrue();
  }

  @Test
  void autoRefundSkipsWeekendsWhenCounting() {
    // Received Fri 2027-03-05: business days Mon, Tue, Wed, so due Wed 2027-03-10 00:00 KST.
    Instant received = Instant.parse("2027-03-05T03:00:00Z");
    assertThat(
            BusinessDays.autoRefundDue(
                received, Instant.parse("2027-03-09T14:59:59Z"), NO_HOLIDAYS)) // Tue 23:59 KST
        .isFalse();
    assertThat(
            BusinessDays.autoRefundDue(
                received, Instant.parse("2027-03-09T15:00:00Z"), NO_HOLIDAYS)) // Wed 00:00 KST
        .isTrue();
  }
}
