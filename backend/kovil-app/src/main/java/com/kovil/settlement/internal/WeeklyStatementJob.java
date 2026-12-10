package com.kovil.settlement.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Monday 06:00 KST: saves the statement of the week that just ended. Runs with no staff actor. */
@Component
class WeeklyStatementJob {

  static final ZoneId KST = WeeklyStatementService.KST;

  private final WeeklyStatementService statements;
  private final Clock clock;

  WeeklyStatementJob(WeeklyStatementService statements, Clock clock) {
    this.statements = statements;
    this.clock = clock;
  }

  @HeartbeatJob(value = "settlement-weekly-statement", maxLagMinutes = 10080)
  @Scheduled(cron = "0 0 6 * * MON", zone = "Asia/Seoul")
  void runWeekly() {
    statements.create(null, LocalDate.now(clock.withZone(KST)).minusWeeks(1));
  }
}
