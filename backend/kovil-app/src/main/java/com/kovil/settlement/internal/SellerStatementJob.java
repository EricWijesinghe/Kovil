package com.kovil.settlement.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Monday 00:30 KST: writes the statements of the week that just closed. */
@Component
class SellerStatementJob {

  private final SellerStatementService statements;
  private final Clock clock;

  SellerStatementJob(SellerStatementService statements, Clock clock) {
    this.statements = statements;
    this.clock = clock;
  }

  @HeartbeatJob(value = "settlement-weekly-statement", maxLagMinutes = 11520)
  @Scheduled(cron = "0 30 0 * * MON", zone = "Asia/Seoul")
  void runWeekly() {
    statements.issue(LocalDate.now(clock.withZone(SellerStatementService.KST)).minusWeeks(1));
  }
}
