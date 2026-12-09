package com.kovil.analytics.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Daily signup-by-nationality rollup. Rebuilds yesterday and today so late sign-ups land. */
@Component
class NationalityJob {

  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  private final NationalityRepository nationality;

  NationalityJob(NationalityRepository nationality) {
    this.nationality = nationality;
  }

  @HeartbeatJob(value = "analytics-nationality", maxLagMinutes = 1560)
  @Scheduled(cron = "${kovil.analytics.nationality-cron:0 20 3 * * *}")
  void rollUp() {
    LocalDate today = LocalDate.now(SEOUL);
    nationality.rebuildDay(today.minusDays(1));
    nationality.rebuildDay(today);
  }
}
