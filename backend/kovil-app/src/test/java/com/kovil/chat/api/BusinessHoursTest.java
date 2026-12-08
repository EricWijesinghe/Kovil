package com.kovil.chat.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BusinessHoursTest {

  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
  private static final LocalDate TUESDAY_HOLIDAY = LocalDate.of(2026, 12, 8);
  private static final BusinessCalendar PLAIN = calendar(Set.of());
  private static final BusinessCalendar WITH_HOLIDAY = calendar(Set.of(TUESDAY_HOLIDAY));

  private static BusinessCalendar calendar(Set<LocalDate> holidays) {
    return new BusinessCalendar(SEOUL, LocalTime.of(9, 0), LocalTime.of(18, 0), holidays);
  }

  private static Instant kst(int month, int day, int hour, int minute) {
    return ZonedDateTime.of(LocalDateTime.of(2026, month, day, hour, minute), SEOUL).toInstant();
  }

  @Test
  void addsWithinTheSameWorkingDay() {
    assertEquals(kst(12, 7, 12, 0), BusinessHours.addBusinessHours(kst(12, 7, 10, 0), 2, PLAIN));
  }

  @Test
  void beforeOpeningCountsFromOpeningTime() {
    assertEquals(kst(12, 7, 10, 0), BusinessHours.addBusinessHours(kst(12, 7, 8, 0), 1, PLAIN));
  }

  @Test
  void afterClosingCountsFromNextMorning() {
    assertEquals(kst(12, 8, 10, 0), BusinessHours.addBusinessHours(kst(12, 7, 19, 0), 1, PLAIN));
  }

  @Test
  void spillsOverClosingIntoTheNextDay() {
    assertEquals(kst(12, 8, 10, 0), BusinessHours.addBusinessHours(kst(12, 7, 17, 0), 2, PLAIN));
  }

  @Test
  void twentyFourBusinessHoursSkipNonWorkingTime() {
    // Mon 10-18 = 8h, Tue 9-18 = 9h, Wed 09:00 + 7h.
    assertEquals(kst(12, 9, 16, 0), BusinessHours.addBusinessHours(kst(12, 7, 10, 0), 24, PLAIN));
  }

  @Test
  void fridayEveningSkipsTheWeekend() {
    // Fri 17-18 = 1h, Mon 14 9h, Tue 15 9h, Wed 16 09:00 + 5h.
    assertEquals(kst(12, 16, 14, 0), BusinessHours.addBusinessHours(kst(12, 11, 17, 0), 24, PLAIN));
  }

  @Test
  void listedHolidaySkipsTheWholeDay() {
    // Mon 17-18 = 1h, Tue is a holiday, Wed 09:00 + 1h.
    assertEquals(
        kst(12, 9, 10, 0), BusinessHours.addBusinessHours(kst(12, 7, 17, 0), 2, WITH_HOLIDAY));
  }

  @Test
  void zeroHoursOutsideWorkingTimeReturnsNextOpening() {
    assertEquals(kst(12, 7, 9, 0), BusinessHours.addBusinessHours(kst(12, 5, 12, 0), 0, PLAIN));
  }

  @Test
  void isDeterministicForTheSameInput() {
    Instant start = kst(12, 7, 14, 30);
    assertEquals(
        BusinessHours.addBusinessHours(start, 24, PLAIN),
        BusinessHours.addBusinessHours(start, 24, PLAIN));
  }

  @Test
  void rejectsNegativeHours() {
    assertThrows(
        IllegalArgumentException.class,
        () -> BusinessHours.addBusinessHours(kst(12, 7, 10, 0), -1, PLAIN));
  }

  @Test
  void calendarRejectsEmptyOrInvertedWindow() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new BusinessCalendar(SEOUL, LocalTime.of(18, 0), LocalTime.of(9, 0), Set.of()));
  }
}
