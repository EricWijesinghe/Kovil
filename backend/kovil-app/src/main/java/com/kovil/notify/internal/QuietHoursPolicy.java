package com.kovil.notify.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

/**
 * Legal floor for ad-type messages: 21:00 to 08:00 Asia/Seoul is blocked. In code, not in settings,
 * so a settings edit cannot widen it. Window is an Assumption (ADR-034); verify with counsel.
 */
final class QuietHoursPolicy {

  static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
  static final LocalTime START = LocalTime.of(21, 0);
  static final LocalTime END = LocalTime.of(8, 0);

  private QuietHoursPolicy() {}

  /** Empty when sending is allowed now; otherwise the instant the quiet window ends. */
  static Optional<Instant> nextAllowed(Instant now) {
    ZonedDateTime local = now.atZone(ZONE);
    LocalTime time = local.toLocalTime();
    boolean quiet = !time.isBefore(START) || time.isBefore(END);
    if (!quiet) {
      return Optional.empty();
    }
    LocalDate day = time.isBefore(END) ? local.toLocalDate() : local.toLocalDate().plusDays(1);
    return Optional.of(day.atTime(END).atZone(ZONE).toInstant());
  }
}
