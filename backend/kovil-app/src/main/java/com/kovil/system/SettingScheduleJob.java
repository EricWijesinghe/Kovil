package com.kovil.system;

import com.kovil.system.health.JobHeartbeat;
import java.time.Clock;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Applies due scheduled setting changes once a minute. */
@Component
class SettingScheduleJob {

  private final SettingScheduleService schedules;
  private final Clock clock;
  private final JobHeartbeat heartbeats;

  SettingScheduleJob(SettingScheduleService schedules, Clock clock, JobHeartbeat heartbeats) {
    this.schedules = schedules;
    this.clock = clock;
    this.heartbeats = heartbeats;
  }

  @Scheduled(cron = "${kovil.settings.schedule-cron:0 * * * * *}")
  void run() {
    Instant now = clock.instant();
    schedules.applyDue(now);
    heartbeats.beat(JobHeartbeat.SETTING_SCHEDULE, now);
  }
}
