package com.kovil.system;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.registry.SettingRegistry;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/**
 * Critical-setting change requests: request, then apply after the 24 h cooldown. Each step is
 * audited.
 */
@Service
public class ChangeRequestService {

  static final int MAX_PAGE = 100;
  static final String REQUESTED = "setting.critical.change_requested";
  static final String APPLIED = "setting.critical.applied";
  private static final String TARGET_TYPE = "change_request";

  private final Clock clock;
  private final ChangeRequestRepository changes;
  private final SettingsRepository settings;
  private final SettingWriter writer;
  private final SettingRegistry registry;
  private final AuditWriter audit;
  private final StepUpVerifier stepUp;
  private final IntegrationSecrets secrets;

  ChangeRequestService(
      Clock clock,
      ChangeRequestRepository changes,
      SettingsRepository settings,
      SettingWriter writer,
      SettingRegistry registry,
      AuditWriter audit,
      StepUpVerifier stepUp,
      IntegrationSecrets secrets) {
    this.clock = clock;
    this.changes = changes;
    this.settings = settings;
    this.writer = writer;
    this.registry = registry;
    this.audit = audit;
    this.stepUp = stepUp;
    this.secrets = secrets;
  }

  @Transactional(readOnly = true)
  public List<ChangeRequest> page(UUID cursor, int limit) {
    return changes.page(cursor, Math.max(1, Math.min(MAX_PAGE, limit)));
  }

  @Transactional
  public ChangeRequest request(
      Actor actor, String key, JsonNode value, String idemKey, String stepUpToken) {
    CriticalGuard.require(actor, stepUp, stepUpToken);
    JsonNode proposed = secrets.isSecret(key) ? secrets.prepare(key, value) : value;
    return enqueue(actor, key, proposed, idemKey);
  }

  /**
   * Opens a pending change without a guard check; callers enforce authority first. Not
   * transactional itself so a refusal does not mark an enclosing transaction rollback-only.
   */
  ChangeRequest enqueue(Actor actor, String key, JsonNode value, String idemKey) {
    Optional<ChangeRequest> replay =
        idemKey == null ? Optional.empty() : changes.findByIdempotencyKey(idemKey);
    if (replay.isPresent()) {
      return replay.get();
    }
    settings.find(key).orElseThrow(() -> ProblemException.notFound("setting not found"));
    if (changes.findPending(key).isPresent()) {
      throw ProblemException.conflict(
          ProblemException.ILLEGAL_TRANSITION, "change already pending");
    }
    UUID id = Ids.newUuidV7();
    changes.insert(id, key, value.toString(), actor.userId(), Instant.now(clock), idemKey);
    String shown = secrets.isSecret(key) ? IntegrationSecrets.REDACTED : value.toString();
    String after = "{\"settingKey\":\"" + key + "\",\"alert\":true,\"value\":" + shown + "}";
    audit.append(event(actor, REQUESTED, id, null, after));
    return changes.find(id).orElseThrow();
  }

  @Transactional
  public ChangeRequest apply(Actor actor, UUID id, String stepUpToken) {
    CriticalGuard.require(actor, stepUp, stepUpToken);
    ChangeRequest cr =
        changes.find(id).orElseThrow(() -> ProblemException.notFound("change request not found"));
    if (!"PENDING".equals(cr.status())) {
      throw ProblemException.conflict(ProblemException.ILLEGAL_TRANSITION, "change is not pending");
    }
    Instant now = Instant.now(clock);
    if (now.isBefore(cr.applicableAt())) {
      throw ProblemException.conflict(
          ProblemException.COOLDOWN_ACTIVE, "24 h cooldown not elapsed");
    }
    Setting before = settings.lockForUpdate(List.of(cr.settingKey())).get(cr.settingKey());
    if (before == null) {
      throw ProblemException.notFound("setting not found");
    }
    if (!changes.markApplied(id, now)) {
      throw ProblemException.conflict(ProblemException.ILLEGAL_TRANSITION, "change is not pending");
    }
    if (secrets.isSecret(cr.settingKey())) {
      secrets.apply(actor, cr.settingKey(), cr.proposedValue(), id);
      audit.append(
          event(actor, APPLIED, id, IntegrationSecrets.REDACTED, IntegrationSecrets.REDACTED));
      return changes.find(id).orElseThrow();
    }
    String group = registry.spec(cr.settingKey()).orElseThrow().group();
    writer.write(
        actor.userId(),
        actor.highestRole().orElse(null),
        new SettingWrite(
            cr.settingKey(),
            group,
            before.value(),
            cr.proposedValue(),
            "change_request:" + id,
            id));
    audit.append(
        event(actor, APPLIED, id, before.value().toString(), cr.proposedValue().toString()));
    return changes.find(id).orElseThrow();
  }

  boolean hasPending(String key) {
    return changes.findPending(key).isPresent();
  }

  private static AuditEvent event(
      Actor actor, String action, UUID id, String before, String after) {
    return new AuditEvent(
        actor.userId(),
        actor.highestRole().orElse(null),
        action,
        TARGET_TYPE,
        id.toString(),
        null,
        before,
        after);
  }
}
