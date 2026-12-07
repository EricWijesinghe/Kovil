package com.kovil.audit;

import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Audit reads. Every read is itself appended to the chain. */
@Service
public class AuditService {

  static final int DEFAULT_LIMIT = 50;
  static final int MAX_LIMIT = 100;
  private static final String READ_ACTION = "audit.read";

  private final AuditRepository repository;
  private final AuditWriter writer;

  AuditService(AuditRepository repository, AuditWriter writer) {
    this.repository = repository;
    this.writer = writer;
  }

  @Transactional
  public List<AuditRow> query(Actor actor, AuditQuery query, Integer limit) {
    int size = clamp(limit);
    writer.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            READ_ACTION,
            "audit_log",
            null,
            null,
            null,
            null));
    return repository.page(query, size);
  }

  /** Full-chain verification. Returns the first broken seq, or empty when intact. */
  @Transactional(readOnly = true)
  public Optional<Long> verifyChain() {
    return AuditChainVerifier.firstBrokenSeq(repository.chain());
  }

  static int clamp(Integer limit) {
    if (limit == null) {
      return DEFAULT_LIMIT;
    }
    return Math.max(1, Math.min(MAX_LIMIT, limit));
  }
}
