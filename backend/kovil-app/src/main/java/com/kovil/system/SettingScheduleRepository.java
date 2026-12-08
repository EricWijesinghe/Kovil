package com.kovil.system;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class SettingScheduleRepository {

  static final String PENDING = "PENDING";
  static final String APPLIED = "APPLIED";
  static final String CANCELLED = "CANCELLED";
  static final String FAILED = "FAILED";

  private static final String SELECT =
      "SELECT id, key, value::text AS value_json, apply_at, created_by, status, applied_at,"
          + " change_request_id, failure_reason, created_at FROM setting_schedule";

  private final JdbcClient jdbc;

  SettingScheduleRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, String key, String valueJson, Instant applyAt, long createdBy, Instant now) {
    jdbc.sql(
            """
            INSERT INTO setting_schedule (id, key, value, apply_at, created_by, created_at)
            VALUES (:id, :k, CAST(:v AS jsonb), :at, :by, :now)
            """)
        .param("id", id)
        .param("k", key)
        .param("v", valueJson)
        .param("at", Timestamp.from(applyAt))
        .param("by", createdBy)
        .param("now", Timestamp.from(now))
        .update();
  }

  Optional<SettingSchedule> find(UUID id) {
    return jdbc.sql(SELECT + " WHERE id = :id")
        .param("id", id)
        .query((rs, n) -> map(rs))
        .optional();
  }

  List<SettingSchedule> list(int limit) {
    return jdbc.sql(SELECT + " ORDER BY apply_at, id LIMIT :l")
        .param("l", limit)
        .query((rs, n) -> map(rs))
        .list();
  }

  /** Ids of pending schedules that are due, oldest first. */
  List<UUID> dueIds(Instant now, int limit) {
    return jdbc.sql(
            "SELECT id FROM setting_schedule WHERE status = 'PENDING' AND apply_at <= :now"
                + " ORDER BY apply_at LIMIT :l")
        .param("now", Timestamp.from(now))
        .param("l", limit)
        .query((rs, n) -> rs.getObject("id", UUID.class))
        .list();
  }

  /** Locks one schedule row if it is still pending. Rows locked by another worker are skipped. */
  Optional<SettingSchedule> findPendingForUpdate(UUID id) {
    return jdbc.sql(SELECT + " WHERE id = :id AND status = 'PENDING' FOR UPDATE SKIP LOCKED")
        .param("id", id)
        .query((rs, n) -> map(rs))
        .optional();
  }

  boolean cancel(UUID id) {
    return jdbc.sql(
                "UPDATE setting_schedule SET status = 'CANCELLED' WHERE id = :id AND status = 'PENDING'")
            .param("id", id)
            .update()
        == 1;
  }

  void markApplied(UUID id, Instant at, UUID changeRequestId) {
    jdbc.sql(
            "UPDATE setting_schedule SET status = 'APPLIED', applied_at = :at,"
                + " change_request_id = :cr WHERE id = :id")
        .param("at", Timestamp.from(at))
        .param("cr", changeRequestId)
        .param("id", id)
        .update();
  }

  void markFailed(UUID id, String reason) {
    jdbc.sql("UPDATE setting_schedule SET status = 'FAILED', failure_reason = :r WHERE id = :id")
        .param("r", reason)
        .param("id", id)
        .update();
  }

  private static SettingSchedule map(ResultSet rs) throws SQLException {
    Timestamp applied = rs.getTimestamp("applied_at");
    return new SettingSchedule(
        rs.getObject("id", UUID.class),
        rs.getString("key"),
        SettingsRepository.parse(rs.getString("value_json")),
        rs.getTimestamp("apply_at").toInstant(),
        rs.getLong("created_by"),
        rs.getString("status"),
        applied == null ? null : applied.toInstant(),
        rs.getObject("change_request_id", UUID.class),
        rs.getString("failure_reason"),
        rs.getTimestamp("created_at").toInstant());
  }
}
