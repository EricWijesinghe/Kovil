package com.kovil.chat.internal;

import com.kovil.chat.api.BusinessCalendar;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ReplyDeadlineConfig {

  @Bean
  BusinessCalendar chatBusinessCalendar(
      @Value("${kovil.chat.deadline.zone:Asia/Seoul}") ZoneId zone,
      @Value("${kovil.chat.deadline.open:09:00}") LocalTime open,
      @Value("${kovil.chat.deadline.close:18:00}") LocalTime close,
      @Value("${kovil.chat.deadline.holidays:}") String holidays) {
    return new BusinessCalendar(zone, open, close, parseHolidays(holidays));
  }

  /** Comma-separated ISO dates, e.g. {@code 2026-12-25,2027-01-01}. Blank means none. */
  static Set<LocalDate> parseHolidays(String csv) {
    return Arrays.stream(csv.split(","))
        .map(String::trim)
        .filter(day -> !day.isEmpty())
        .map(LocalDate::parse)
        .collect(Collectors.toUnmodifiableSet());
  }
}
