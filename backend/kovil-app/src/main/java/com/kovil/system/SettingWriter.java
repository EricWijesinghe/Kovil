package com.kovil.system;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Role;
import com.kovil.system.live.ConfigEpoch;
import com.kovil.system.registry.SettingJson;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * The one write path for stored values: row update, append-only history row, audit row. Callers
 * hold the system_settings row lock and the transaction.
 */
@Component
class SettingWriter {

  static final String UPDATED = "settings.update";
  static final String TARGET_TYPE = "system_setting";

  private final SettingsRepository settings;
  private final SettingHistoryRepository history;
  private final AuditWriter audit;
  private final ConfigEpoch epoch;

  SettingWriter(
      SettingsRepository settings,
      SettingHistoryRepository history,
      AuditWriter audit,
      ConfigEpoch epoch) {
    this.settings = settings;
    this.history = history;
    this.audit = audit;
    this.epoch = epoch;
  }

  /** Returns the new version number. */
  int write(long actorId, Role role, SettingWrite write) {
    String actorRole = role == null ? null : role.name();
    int version =
        history.append(
            write.key(),
            write.oldStored(),
            write.newStored(),
            actorId,
            actorRole,
            write.reason(),
            write.changeRequestId());
    settings.update(write.key(), write.newStored().toString(), actorId);
    epoch.bump(write.key());
    Map<String, Object> after =
        Map.of(
            "group", write.group(),
            "old", write.oldStored(),
            "new", write.newStored(),
            "version", version);
    audit.append(
        new AuditEvent(
            actorId,
            role,
            UPDATED,
            TARGET_TYPE,
            write.key(),
            null,
            null,
            SettingJson.of(after).toString()));
    return version;
  }
}
