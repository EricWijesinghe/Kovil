package com.kovil.audit;

import com.kovil.shared.security.Role;

/**
 * One privileged action. {@code before}/{@code after} are JSON text (or null). A null requestId is
 * replaced with a fresh UUIDv7 by {@link AuditWriter}.
 */
public record AuditEvent(
    Long actorId,
    Role actorRole,
    String action,
    String targetType,
    String targetId,
    String requestId,
    String before,
    String after) {

  public AuditEvent {
    if (action == null || action.isBlank()) {
      throw new IllegalArgumentException("action required");
    }
  }
}
