package com.kovil.trust.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Appends one audit row per trust decision. Callers must already be inside a transaction. */
@Component
class TrustAudit {

  private final AuditWriter writer;

  TrustAudit(AuditWriter writer) {
    this.writer = writer;
  }

  /** Actor may be null for anonymous intake (takedown notices). */
  void record(Actor actor, String action, String targetType, UUID target, String status) {
    writer.append(
        new AuditEvent(
            actor == null ? null : actor.userId(),
            actor == null ? null : actor.highestRole().orElse(null),
            action,
            targetType,
            target.toString(),
            null,
            null,
            "{\"status\":\"" + status + "\"}"));
  }
}
