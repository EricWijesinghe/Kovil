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
  void autoRefundIsDueOnlyAfterTheThirdBusinessDayEnds() {
    // Arrived Mon 2027-03-01 10:00 KST: business days Tue, Wed, Thu; due Fri 2027-03-05 00:00 KST.
    Instant arrived = Instant.parse("2027-03-01T01:00:00Z");
    assertThat(BusinessDays.autoRefundDueAt(arrived, NO_HOLIDAYS))
        .isEqualTo(Instant.parse("2027-03-04T15:00:00Z"));
    assertThat(
            BusinessDays.autoRefundDue(arrived, Instant.parse("2027-03-04T14:59:59Z"), NO_HOLIDAYS))
        .isFalse();
    assertThat(
            BusinessDays.autoRefundDue(arrived, Instant.parse("2027-03-04T15:00:00Z"), NO_HOLIDAYS))
        .isTrue();
  }

  @Test
  void autoRefundSkipsWeekendsAndHolidays() {
    // Arrived Fri 2027-03-05: Mon 8 is a holiday, so Tue 9, Wed 10, Thu 11; due Fri 12 00:00 KST.
    Instant arrived = Instant.parse("2027-03-05T03:00:00Z");
    Set<LocalDate> holidays = Set.of(LocalDate.of(2027, 3, 8));
    assertThat(BusinessDays.autoRefundDueAt(arrived, holidays))
        .isEqualTo(Instant.parse("2027-03-11T15:00:00Z"));
  }

  @Test
  void arrivalLateAtNightCountsByKoreanDate() {
    // 2027-03-01T16:00Z is Tue 2 01:00 KST: Wed, Thu, Fri; due Sat 2027-03-06 00:00 KST.
    assertThat(BusinessDays.autoRefundDueAt(Instant.parse("2027-03-01T16:00:00Z"), NO_HOLIDAYS))
        .isEqualTo(Instant.parse("2027-03-05T15:00:00Z"));
  }

  @Test
  void koreanPublicHolidaysIncludeSubstituteDays() {
    assertThat(BusinessDays.KR_PUBLIC_HOLIDAYS)
        .contains(
            LocalDate.of(2026, 9, 25), // Chuseok
            LocalDate.of(2026, 9, 28), // substitute for Chuseok on Saturday
            LocalDate.of(2027, 2, 9), // substitute for Seollal on Sunday
            LocalDate.of(2027, 12, 27)); // substitute for Christmas on Saturday
  }

  @Test
  void holidayCsvAddsToTheBuiltInCalendarAndRejectsGarbage() {
    assertThat(BusinessDays.holidays("2027-04-01, 2027-04-02"))
        .contains(LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 2), LocalDate.of(2027, 1, 1));
    assertThat(BusinessDays.holidays("")).isEqualTo(BusinessDays.KR_PUBLIC_HOLIDAYS);
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> BusinessDays.holidays("tomorrow"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
