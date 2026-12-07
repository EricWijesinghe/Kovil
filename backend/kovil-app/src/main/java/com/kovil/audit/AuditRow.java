package com.kovil.audit;

import com.kovil.shared.security.Role;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * One audit row as read back. {@code actorPublicId} is the user's UUID (null for system actions).
 */
public record AuditRow(
    long id,
    long seq,
    OffsetDateTime occurredAt,
    UUID actorPublicId,
    Role actorRole,
    String action,
    String targetType,
    String targetId,
    String requestId,
    String beforeJson,
    String afterJson) {

  static AuditRow from(ResultSet rs) throws SQLException {
    String role = rs.getString("actor_role");
    String actor = rs.getString("actor_public_id");
    return new AuditRow(
        rs.getLong("id"),
        rs.getLong("seq"),
        rs.getObject("created_at", OffsetDateTime.class),
        actor == null ? null : UUID.fromString(actor),
        role == null ? null : Role.valueOf(role),
        rs.getString("action"),
        rs.getString("target_type"),
        rs.getString("target_id"),
        rs.getString("request_id"),
        rs.getString("before_text"),
        rs.getString("after_text"));
  }
}
