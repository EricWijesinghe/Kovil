package com.kovil.system;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** Settings reads and writes. Non-critical keys apply now; critical keys become change requests. */
@Service
public class SettingsService {

  private static final String UPDATED = "setting.updated";
  private static final String TARGET_TYPE = "system_setting";

  private final SettingsRepository settings;
  private final ChangeRequestService changes;
  private final AuditWriter audit;

  SettingsService(SettingsRepository settings, ChangeRequestService changes, AuditWriter audit) {
    this.settings = settings;
    this.changes = changes;
    this.audit = audit;
  }

  @Transactional(readOnly = true)
  public List<Setting> list() {
    return settings.findAll();
  }

  @Transactional
  public UpdateOutcome update(
      Actor actor, String key, JsonNode value, String idemKey, String stepUpToken) {
    Setting current =
        settings.find(key).orElseThrow(() -> ProblemException.notFound("setting not found"));
    if (current.critical()) {
      return new UpdateOutcome.Requested(changes.request(actor, key, value, idemKey, stepUpToken));
    }
    settings.update(key, value.toString(), actor.userId());
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            UPDATED,
            TARGET_TYPE,
            key,
            null,
            current.value().toString(),
            value.toString()));
    return new UpdateOutcome.Applied(settings.find(key).orElseThrow());
  }
}
