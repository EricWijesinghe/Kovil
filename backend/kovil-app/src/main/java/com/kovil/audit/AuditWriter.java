package com.kovil.audit;

import com.kovil.shared.id.Ids;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Appends to the hash chain. Must run inside the caller's transaction so the audited change and its
 * audit row commit or roll back together. The advisory lock serializes chain heads across nodes.
 */
@Service
public class AuditWriter {

  static final long CHAIN_LOCK_KEY = 0x4B4F56494CL; // "KOVIL" as hex
  private static final long FIRST_SEQ = 1L;

  private final AuditRepository repository;
  private final Clock clock;

  public AuditWriter(AuditRepository repository, Clock clock) {
    this.repository = repository;
    this.clock = clock;
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void append(AuditEvent event) {
    repository.lockChain();
    var head = repository.head();
    long seq = head.map(h -> h.seq() + 1).orElse(FIRST_SEQ);
    String prev = head.map(AuditRepository.Head::rowHash).orElse(null);
    AuditEvent filled = withRequestId(event);
    repository.insert(seq, Instant.now(clock), filled, prev);
  }

  private static AuditEvent withRequestId(AuditEvent e) {
    if (e.requestId() != null) {
      return e;
    }
    return new AuditEvent(
        e.actorId(),
        e.actorRole(),
        e.action(),
        e.targetType(),
        e.targetId(),
        Ids.newUuidV7().toString(),
        e.before(),
        e.after());
  }
}
