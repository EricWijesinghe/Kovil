package com.kovil.shared.scheduling;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import org.springframework.scheduling.Trigger;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.ScheduledMethodRunnable;

/**
 * Task scheduler that records a heartbeat after every successful {@link HeartbeatJob} run and
 * remembers each named job so the health page lists all of them, including ones not yet run. Tasks
 * without the annotation run unwrapped; a test keeps every {@code @Scheduled} method annotated.
 */
public class HeartbeatTaskScheduler extends ThreadPoolTaskScheduler {

  /** A registered job and the lag after which the health page marks it failed. */
  public record JobSpec(String name, Duration maxLag) {}

  private final JobHeartbeat heartbeats;
  private final Clock clock;
  private final Map<String, JobSpec> jobs = new ConcurrentHashMap<>();

  public HeartbeatTaskScheduler(JobHeartbeat heartbeats, Clock clock) {
    this.heartbeats = heartbeats;
    this.clock = clock;
  }

  /** Every job registered at startup, sorted by name. */
  public Collection<JobSpec> jobs() {
    return jobs.values().stream().sorted(Comparator.comparing(JobSpec::name)).toList();
  }

  @Override
  public ScheduledFuture<?> schedule(Runnable task, Trigger trigger) {
    return super.schedule(tracked(task), trigger);
  }

  @Override
  public ScheduledFuture<?> schedule(Runnable task, Instant startTime) {
    return super.schedule(tracked(task), startTime);
  }

  @Override
  public ScheduledFuture<?> scheduleAtFixedRate(Runnable task, Duration period) {
    return super.scheduleAtFixedRate(tracked(task), period);
  }

  @Override
  public ScheduledFuture<?> scheduleAtFixedRate(Runnable task, Instant startTime, Duration period) {
    return super.scheduleAtFixedRate(tracked(task), startTime, period);
  }

  @Override
  public ScheduledFuture<?> scheduleWithFixedDelay(Runnable task, Duration delay) {
    return super.scheduleWithFixedDelay(tracked(task), delay);
  }

  @Override
  public ScheduledFuture<?> scheduleWithFixedDelay(
      Runnable task, Instant startTime, Duration delay) {
    return super.scheduleWithFixedDelay(tracked(task), startTime, delay);
  }

  private Runnable tracked(Runnable task) {
    if (!(task instanceof ScheduledMethodRunnable scheduled)) {
      return task;
    }
    HeartbeatJob job = scheduled.getMethod().getAnnotation(HeartbeatJob.class);
    if (job == null) {
      return task;
    }
    jobs.putIfAbsent(
        job.value(), new JobSpec(job.value(), Duration.ofMinutes(job.maxLagMinutes())));
    return () -> {
      task.run();
      heartbeats.beat(job.value(), clock.instant());
    };
  }
}
