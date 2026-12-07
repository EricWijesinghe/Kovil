package com.kovil.system.health;

import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Last successful run per scheduled job. Written by the job, read by the health page. */
@Repository
public class JobHeartbeat {

  public static final String SETTING_SCHEDULE = "setting-schedule";

  private final JdbcClient jdbc;

  public JobHeartbeat(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public void beat(String job, Instant at) {
    jdbc.sql(
            """
            INSERT INTO job_heartbeat (job_name, last_run_at) VALUES (:j, :t)
            ON CONFLICT (job_name) DO UPDATE SET last_run_at = EXCLUDED.last_run_at
            """)
        .param("j", job)
        .param("t", java.sql.Timestamp.from(at))
        .update();
  }

  public Optional<Instant> lastRun(String job) {
    return jdbc.sql("SELECT last_run_at FROM job_heartbeat WHERE job_name = :j")
        .param("j", job)
        .query(java.sql.Timestamp.class)
        .optional()
        .map(java.sql.Timestamp::toInstant);
  }
}
