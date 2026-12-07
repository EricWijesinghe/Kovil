package com.kovil.shared.scheduling;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Replaces Boot's default scheduler so every {@code @HeartbeatJob} run is recorded. */
@Configuration
class SchedulingConfig {

  @Bean(name = "taskScheduler")
  HeartbeatTaskScheduler taskScheduler(JobHeartbeat heartbeats, Clock clock) {
    HeartbeatTaskScheduler scheduler = new HeartbeatTaskScheduler(heartbeats, clock);
    scheduler.setThreadNamePrefix("scheduling-");
    return scheduler;
  }
}
