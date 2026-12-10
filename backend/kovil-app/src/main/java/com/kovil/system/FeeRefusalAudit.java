package com.kovil.system;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Actor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Audit row for a refused fee-key write. Runs in its own transaction so the row commits even when
 * the caller then throws and its own transaction rolls back.
 */
@Component
public class FeeRefusalAudit {

  public static final String ACTION = "settings.fee_refused";

  private final AuditWriter audit;
  private final TransactionTemplate requiresNew;

  public FeeRefusalAudit(AuditWriter audit, PlatformTransactionManager txManager) {
    this.audit = audit;
    this.requiresNew = new TransactionTemplate(txManager);
    this.requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  }

  public void recordGenericRefusal(Actor actor, String key) {
    requiresNew.executeWithoutResult(
        status ->
            audit.append(
                new AuditEvent(
                    actor.userId(),
                    actor.highestRole().orElse(null),
                    ACTION,
                    SettingWriter.TARGET_TYPE,
                    key,
                    null,
                    null,
                    null)));
  }
}
