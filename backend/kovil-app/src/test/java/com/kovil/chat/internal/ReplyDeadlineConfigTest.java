package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ReplyDeadlineConfigTest {

  @Test
  void blankHolidayListMeansNoHolidays() {
    assertThat(ReplyDeadlineConfig.parseHolidays(" ")).isEmpty();
  }

  @Test
  void parsesCommaSeparatedIsoDatesIgnoringBlanks() {
    assertThat(ReplyDeadlineConfig.parseHolidays("2026-12-25, 2027-01-01,"))
        .containsExactlyInAnyOrder(LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 1));
  }

  @Test
  void rejectsMalformedHolidayDate() {
    assertThatThrownBy(() -> ReplyDeadlineConfig.parseHolidays("25-12-2026"))
        .isInstanceOf(java.time.format.DateTimeParseException.class);
  }
}
