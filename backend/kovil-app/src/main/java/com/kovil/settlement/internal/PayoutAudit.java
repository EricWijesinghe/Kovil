package com.kovil.settlement.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Role;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Every payout state change is appended to the hash-chained audit log in the same transaction. */
@Component
class PayoutAudit {

  private static final String TARGET_TYPE = "payout";

  private final AuditWriter writer;

  PayoutAudit(AuditWriter writer) {
    this.writer = writer;
  }

  void record(Long actorId, Role actorRole, String action, UUID payoutId) {
    writer.append(
        new AuditEvent(
            actorId, actorRole, action, TARGET_TYPE, payoutId.toString(), null, null, null));
  }
}
