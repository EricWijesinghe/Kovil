package com.kovil.system.health;

import java.io.File;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Real probes for the console health page (spec 4.9). Each check returns OK, FAILED, or UNMEASURED.
 * UNMEASURED means the dependency is disabled in this environment or no measurement exists yet,
 * never a green guess.
 */
@Service
public class HealthChecks {

  public static final String OK = "OK";
  public static final String FAILED = "FAILED";
  public static final String UNMEASURED = "UNMEASURED";

  static final Duration OUTBOX_MAX_LAG = Duration.ofMinutes(5);
  static final Duration PAYMENT_MAX_SUCCESS_AGE = Duration.ofHours(24);
  static final Duration NOTIFY_MAX_SUCCESS_AGE = Duration.ofHours(24);
  static final Duration JOB_MAX_AGE = Duration.ofHours(2);
  static final long QUEUE_MAX_DEPTH = 10_000L;
  static final double HEAP_MAX_USED = 0.90;
  static final double DISK_MIN_FREE = 0.10;

  private final JdbcClient jdbc;
  private final JobHeartbeat heartbeats;
  private final Clock clock;

  public HealthChecks(JdbcClient jdbc, JobHeartbeat heartbeats, Clock clock) {
    this.jdbc = jdbc;
    this.heartbeats = heartbeats;
    this.clock = clock;
  }

  /** One row per check. The database probe is the only one that can fail the page outright. */
  public record Result(String id, String status, String detail) {}

  public List<Result> all() {
    List<Result> out = new ArrayList<>();
    out.add(database());
    out.add(outbox());
    out.add(queueDepth());
    out.add(paymentSuccess());
    out.add(notifySuccess());
    out.add(job());
    out.add(host());
    out.add(new Result("valkey", UNMEASURED, "disabled in this environment"));
    out.add(new Result("ai.budget_burn", UNMEASURED, "token budget is not expressed in KRW yet"));
    out.add(
        new Result("app.version_distribution", UNMEASURED, "client version telemetry not wired"));
    out.add(new Result("backup.last", UNMEASURED, "no backup record table"));
    out.add(new Result("integration.status", UNMEASURED, "integration tests not run from here"));
    return out;
  }

  private Result database() {
    try {
      jdbc.sql("SELECT 1").query(Integer.class).single();
      return new Result("db", OK, null);
    } catch (RuntimeException e) {
      return new Result("db", FAILED, e.getClass().getSimpleName());
    }
  }

  private Result outbox() {
    Map<String, Object> row =
        jdbc.sql(
                """
                SELECT count(*) FILTER (WHERE status = 'QUEUED') AS queued,
                       COALESCE(EXTRACT(EPOCH FROM (now() - min(created_at)
                         FILTER (WHERE status = 'QUEUED'))), 0)::bigint AS oldest_s
                  FROM event_outbox
                """)
            .query()
            .singleRow();
    long oldest = ((Number) row.get("oldest_s")).longValue();
    long queued = ((Number) row.get("queued")).longValue();
    String detail = queued + " queued, oldest " + oldest + "s";
    return new Result("outbox.lag", oldest > OUTBOX_MAX_LAG.getSeconds() ? FAILED : OK, detail);
  }

  private Result queueDepth() {
    long queued =
        ((Number)
                jdbc.sql("SELECT count(*) AS n FROM event_outbox WHERE status = 'QUEUED'")
                    .query()
                    .singleRow()
                    .get("n"))
            .longValue();
    return new Result("queue.depth", queued > QUEUE_MAX_DEPTH ? FAILED : OK, queued + " queued");
  }

  private Result paymentSuccess() {
    return successAge(
        "webhook.lag",
        "SELECT COALESCE(EXTRACT(EPOCH FROM (now() - max(updated_at)))::bigint, -1) AS age_s"
            + " FROM payment_intent WHERE state = 'CONFIRMED'",
        PAYMENT_MAX_SUCCESS_AGE);
  }

  private Result notifySuccess() {
    return successAge(
        "delivery.rate",
        "SELECT COALESCE(EXTRACT(EPOCH FROM (now() - max(created_at)))::bigint, -1) AS age_s"
            + " FROM notify_message WHERE channel IN ('SMS', 'EMAIL')"
            + " AND status IN ('SENT', 'DELIVERED')",
        NOTIFY_MAX_SUCCESS_AGE);
  }

  private Result successAge(String id, String sql, Duration maxAge) {
    long age = ((Number) jdbc.sql(sql).query().singleRow().get("age_s")).longValue();
    if (age < 0) {
      return new Result(id, UNMEASURED, "no successful event yet");
    }
    return new Result(id, age > maxAge.getSeconds() ? FAILED : OK, "last success " + age + "s ago");
  }

  private Result job() {
    Instant now = clock.instant();
    return heartbeats
        .lastRun(JobHeartbeat.SETTING_SCHEDULE)
        .map(
            at -> {
              Duration lag = Duration.between(at, now);
              return new Result(
                  "job.lag",
                  lag.compareTo(JOB_MAX_AGE) > 0 ? FAILED : OK,
                  JobHeartbeat.SETTING_SCHEDULE + " last ran " + lag.toSeconds() + "s ago");
            })
        .orElseGet(() -> new Result("job.lag", UNMEASURED, "no run recorded yet"));
  }

  private Result host() {
    Runtime rt = Runtime.getRuntime();
    double heap = (double) (rt.totalMemory() - rt.freeMemory()) / rt.maxMemory();
    File root = new File(".");
    double diskFree = (double) root.getUsableSpace() / Math.max(1L, root.getTotalSpace());
    boolean ok = heap < HEAP_MAX_USED && diskFree > DISK_MIN_FREE;
    return new Result(
        "host.resources",
        ok ? OK : FAILED,
        String.format("heap %.0f%%, disk free %.0f%%", heap * 100, diskFree * 100));
  }
}
