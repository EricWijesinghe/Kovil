package com.kovil.shared.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.PeriodicTrigger;
import org.springframework.scheduling.support.ScheduledMethodRunnable;

class HeartbeatTaskSchedulerTest {

  private JobHeartbeat heartbeats;
  private HeartbeatTaskScheduler scheduler;

  static class Sample {
    @HeartbeatJob(value = "sample-job", maxLagMinutes = 30)
    @Scheduled(fixedDelay = 60_000)
    void work() {}

    @Scheduled(fixedDelay = 60_000)
    void untracked() {}

    @HeartbeatJob(value = "failing-job")
    @Scheduled(fixedDelay = 60_000)
    void failing() {
      throw new IllegalStateException("boom");
    }
  }

  @BeforeEach
  void setUp() {
    heartbeats = mock(JobHeartbeat.class);
    Clock clock = Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC);
    scheduler = new HeartbeatTaskScheduler(heartbeats, clock);
    scheduler.initialize();
  }

  @AfterEach
  void tearDown() {
    scheduler.shutdown();
  }

  private static Method method(String name) throws NoSuchMethodException {
    return Sample.class.getDeclaredMethod(name);
  }

  @Test
  void successfulRunWritesHeartbeatForAnnotatedJob() throws Exception {
    scheduler.schedule(new ScheduledMethodRunnable(new Sample(), method("work")), Instant.now());

    verify(heartbeats, timeout(2_000)).beat(eq("sample-job"), any(Instant.class));
  }

  @Test
  void registersNamedJobsWithTheirLagLimit() throws Exception {
    scheduler.scheduleWithFixedDelay(
        new ScheduledMethodRunnable(new Sample(), method("work")), Duration.ofHours(1));

    assertThat(scheduler.jobs())
        .containsExactly(new HeartbeatTaskScheduler.JobSpec("sample-job", Duration.ofMinutes(30)));
  }

  @Test
  void unannotatedTaskRunsWithoutHeartbeat() throws Exception {
    var ran = new CountDownLatch(1);
    scheduler.scheduleWithFixedDelay(ran::countDown, Duration.ofHours(1));

    assertThat(ran.await(2, TimeUnit.SECONDS)).isTrue();
    verify(heartbeats, never()).beat(any(), any());
    assertThat(scheduler.jobs()).isEmpty();
  }

  @Test
  void failedRunDoesNotWriteHeartbeat() throws Exception {
    var sample = new Sample();
    scheduler.schedule(new ScheduledMethodRunnable(sample, method("failing")), Instant.now());
    scheduler.schedule(new ScheduledMethodRunnable(sample, method("work")), Instant.now());

    verify(heartbeats, timeout(2_000)).beat(eq("sample-job"), any(Instant.class));
    verify(heartbeats, after(200).never()).beat(eq("failing-job"), any());
  }

  @Test
  void everySchedulingVariantIsTrackedAndRegisters() throws Exception {
    var sample = new Sample();
    var work = new ScheduledMethodRunnable(sample, method("work"));
    var futures =
        List.of(
            scheduler.schedule(work, new PeriodicTrigger(Duration.ofHours(1))),
            scheduler.schedule(work, Instant.now().plus(Duration.ofHours(1))),
            scheduler.scheduleAtFixedRate(work, Duration.ofHours(1)),
            scheduler.scheduleAtFixedRate(
                work, Instant.now().plus(Duration.ofHours(1)), Duration.ofHours(1)),
            scheduler.scheduleWithFixedDelay(work, Duration.ofHours(1)),
            scheduler.scheduleWithFixedDelay(
                work, Instant.now().plus(Duration.ofHours(1)), Duration.ofHours(1)));

    futures.forEach(f -> f.cancel(false));
    assertThat(scheduler.jobs()).hasSize(1);
  }

  @Test
  void configBuildsSchedulerNamedForTheWorkerThreads() {
    HeartbeatTaskScheduler built =
        new SchedulingConfig()
            .taskScheduler(
                mock(JobHeartbeat.class),
                Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC));

    assertThat(built.getThreadNamePrefix()).isEqualTo("scheduling-");
  }
}
