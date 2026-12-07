package com.kovil.privacy.internal;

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
class ExportRepository {

  record ExportRow(
      UUID id,
      long userId,
      String status,
      String objectKey,
      Instant expiresAt,
      Instant requestedAt) {}

  private static final String COLUMNS = "id, user_id, status, object_key, expires_at, requested_at";

  private final JdbcClient jdbc;

  ExportRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Throws DuplicateKeyException when the subject already has an open export. */
  void insertPending(UUID id, long userId, Instant now) {
    jdbc.sql(
            """
            INSERT INTO personal_data_export (id, user_id, status, requested_at)
            VALUES (:id, :user, 'PENDING', :now)
            """)
        .param("id", id)
        .param("user", userId)
        .param("now", Timestamp.from(now))
        .update();
  }

  Optional<ExportRow> find(UUID id) {
    return jdbc.sql("SELECT " + COLUMNS + " FROM personal_data_export WHERE id = :id")
        .param("id", id)
        .query(ExportRepository::row)
        .optional();
  }

  List<ExportRow> pending(int limit) {
    return jdbc.sql(
            "SELECT "
                + COLUMNS
                + " FROM personal_data_export WHERE status = 'PENDING'"
                + " ORDER BY requested_at LIMIT :limit")
        .param("limit", limit)
        .query(ExportRepository::row)
        .list();
  }

  /** Guarded on PENDING, so a repeated worker run cannot flip a finished export back. */
  int markReady(UUID id, String objectKey, Instant expiresAt, Instant now) {
    return jdbc.sql(
            """
            UPDATE personal_data_export
               SET status = 'READY', object_key = :key, expires_at = :expires, completed_at = :now
             WHERE id = :id AND status = 'PENDING'
            """)
        .param("id", id)
        .param("key", objectKey)
        .param("expires", Timestamp.from(expiresAt))
        .param("now", Timestamp.from(now))
        .update();
  }

  int markFailed(UUID id, String failureCode, Instant now) {
    return jdbc.sql(
            """
            UPDATE personal_data_export
               SET status = 'FAILED', failure_code = :code, completed_at = :now
             WHERE id = :id AND status = 'PENDING'
            """)
        .param("id", id)
        .param("code", failureCode)
        .param("now", Timestamp.from(now))
        .update();
  }

  int expireDue(Instant now) {
    return jdbc.sql(
            """
            UPDATE personal_data_export SET status = 'EXPIRED'
             WHERE status = 'READY' AND expires_at <= :now
            """)
        .param("now", Timestamp.from(now))
        .update();
  }

  private static ExportRow row(ResultSet rs, int n) throws SQLException {
    return new ExportRow(
        rs.getObject("id", UUID.class),
        rs.getLong("user_id"),
        rs.getString("status"),
        rs.getString("object_key"),
        toInstant(rs.getTimestamp("expires_at")),
        rs.getTimestamp("requested_at").toInstant());
  }

  private static Instant toInstant(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }
}
