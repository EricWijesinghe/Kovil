package com.kovil.system;

import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Applies due scheduled setting changes once a minute. */
@Component
class SettingScheduleJob {

  private final SettingScheduleService schedules;
  private final Clock clock;

  SettingScheduleJob(SettingScheduleService schedules, Clock clock) {
    this.schedules = schedules;
    this.clock = clock;
  }

  @Scheduled(cron = "${kovil.settings.schedule-cron:0 * * * * *}")
  void run() {
    schedules.applyDue(clock.instant());
  }
}
