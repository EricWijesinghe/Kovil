package com.kovil.system;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Instant;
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

  @HeartbeatJob("setting-schedule")
  @Scheduled(cron = "${kovil.settings.schedule-cron:0 * * * * *}")
  void run() {
    Instant now = clock.instant();
    schedules.applyDue(now);
  }
}
