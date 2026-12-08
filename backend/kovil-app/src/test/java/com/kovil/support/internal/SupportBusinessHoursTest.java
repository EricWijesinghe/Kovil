package com.kovil.support.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class SupportBusinessHoursTest {

  // 2027-03-01 is a Monday. Seoul is UTC+9, so 09:00 KST is 00:00Z.
  // Mon + Tue = 18 business hours; 6 more on Wed reaches 24 at 15:00 KST = 06:00Z.
  @Test
  void twentyFourBusinessHoursSpanTwoFullWorkdaysAndSixHours() {
    Instant created = Instant.parse("2027-03-01T00:00:00Z");
    assertThat(SupportBusinessHours.overdue(created, Instant.parse("2027-03-03T05:59:00Z")))
        .isFalse();
    assertThat(SupportBusinessHours.overdue(created, Instant.parse("2027-03-03T06:00:00Z")))
        .isTrue();
  }

  @Test
  void weekendAndOffHoursDoNotCount() {
    Instant fridayEvening = Instant.parse("2027-03-05T10:00:00Z");
    Instant mondayOpening = Instant.parse("2027-03-08T00:00:00Z");
    assertThat(SupportBusinessHours.businessMinutesBetween(fridayEvening, mondayOpening)).isZero();
    assertThat(
            SupportBusinessHours.businessMinutesBetween(
                Instant.parse("2027-03-05T00:00:00Z"), Instant.parse("2027-03-05T02:00:00Z")))
        .isEqualTo(120L);
  }

  @Test
  void nonPositiveIntervalIsZero() {
    Instant now = Instant.parse("2027-03-01T03:00:00Z");
    assertThat(SupportBusinessHours.businessMinutesBetween(now, now)).isZero();
    assertThat(SupportBusinessHours.businessMinutesBetween(now, now.minusSeconds(60))).isZero();
  }
}
