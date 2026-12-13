package com.kovil.console;

import com.kovil.notify.api.StaffPushApi;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Pushes new urgent queue work (overdue chats, help-requested claims, reported posts) to staff
 * devices running KOVIL Manager. Push only (free Expo push, no SMS or email fallback). Off with
 * {@code kovil.staff-alerts.enabled=false}.
 */
@Component
@ConditionalOnProperty(
    name = "kovil.staff-alerts.enabled",
    havingValue = "true",
    matchIfMissing = true)
class StaffUrgentAlertJob {

  private static final Logger LOG = LoggerFactory.getLogger(StaffUrgentAlertJob.class);

  private final StaffUrgentAlerts alerts;
  private final StaffPushApi push;
  private final Clock clock;

  StaffUrgentAlertJob(StaffUrgentAlerts alerts, StaffPushApi push, Clock clock) {
    this.alerts = alerts;
    this.push = push;
    this.clock = clock;
  }

  @HeartbeatJob("staff-urgent-alerts")
  @Scheduled(fixedDelayString = "${kovil.staff-alerts.interval:PT5M}")
  void run() {
    // Collect commits the cursor first; a push failure then loses one alert, never repeats it.
    alerts
        .collect(clock.instant())
        .ifPresent(
            alert -> {
              List<Long> staff = alerts.recipients();
              int sent = push.push(staff, UrgentAlert.TITLE, alert.body(), alert.data());
              LOG.info("staff urgent alert: {} staff, {} devices", staff.size(), sent);
            });
  }
}
