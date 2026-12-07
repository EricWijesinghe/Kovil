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
class ChangeRequestRepository {

  private static final String SELECT =
      "SELECT id, setting_key, proposed_value::text AS proposed, status, requested_at,"
          + " applicable_at, applied_at FROM change_request";

  private final JdbcClient jdbc;

  ChangeRequestRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, String key, String valueJson, long requestedBy, Instant at, String idemKey) {
    jdbc.sql(
            """
            INSERT INTO change_request (id, setting_key, proposed_value, requested_by, requested_at,
                                        applicable_at, idempotency_key)
            VALUES (:id, :k, CAST(:v AS jsonb), :by, :at, :applicable, :idem)
            """)
        .param("id", id)
        .param("k", key)
        .param("v", valueJson)
        .param("by", requestedBy)
        .param("at", Timestamp.from(at))
        .param("applicable", Timestamp.from(at.plusSeconds(24 * 3600L)))
        .param("idem", idemKey)
        .update();
  }

  Optional<ChangeRequest> find(UUID id) {
    return jdbc.sql(SELECT + " WHERE id = :id")
        .param("id", id)
        .query((rs, n) -> map(rs))
        .optional();
  }

  Optional<ChangeRequest> findPending(String key) {
    return jdbc.sql(SELECT + " WHERE setting_key = :k AND status = 'PENDING'")
        .param("k", key)
        .query((rs, n) -> map(rs))
        .optional();
  }

  Optional<ChangeRequest> findByIdempotencyKey(String idemKey) {
    return jdbc.sql(SELECT + " WHERE idempotency_key = :idem")
        .param("idem", idemKey)
        .query((rs, n) -> map(rs))
        .optional();
  }

  /** Keyset page, newest first. UUIDv7 ids sort by creation time. */
  List<ChangeRequest> page(UUID cursor, int limit) {
    return jdbc.sql(
            SELECT
                + " WHERE (CAST(:c AS uuid) IS NULL OR id < CAST(:c AS uuid)) ORDER BY id DESC"
                + " LIMIT :l")
        .param("c", cursor == null ? null : cursor.toString())
        .param("l", limit)
        .query((rs, n) -> map(rs))
        .list();
  }

  /** Marks applied only if still PENDING. Returns true when this call applied it. */
  boolean markApplied(UUID id, Instant at) {
    int rows =
        jdbc.sql(
                "UPDATE change_request SET status = 'APPLIED', applied_at = :at"
                    + " WHERE id = :id AND status = 'PENDING'")
            .param("at", Timestamp.from(at))
            .param("id", id)
            .update();
    return rows == 1;
  }

  private static ChangeRequest map(ResultSet rs) throws SQLException {
    Timestamp applied = rs.getTimestamp("applied_at");
    return new ChangeRequest(
        rs.getObject("id", UUID.class),
        rs.getString("setting_key"),
        SettingsRepository.parse(rs.getString("proposed")),
        rs.getString("status"),
        rs.getTimestamp("requested_at").toInstant(),
        rs.getTimestamp("applicable_at").toInstant(),
        applied == null ? null : applied.toInstant());
  }
}
