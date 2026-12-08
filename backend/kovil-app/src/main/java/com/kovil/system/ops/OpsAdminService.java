package com.kovil.system.ops;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.system.Setting;
import com.kovil.system.SettingsService;
import com.kovil.system.UpdateOutcome;
import com.kovil.system.ops.ConfirmPolicy.DangerDirection;
import java.util.OptionalLong;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Ops writes: preview with server-side confirm data, then route to apply, change request or
 * kill-off.
 */
@Service
public class OpsAdminService {

  private static final String KILL_OFF_ACTION = "kill_switch.off";
  private static final String TARGET_TYPE = "system_setting";
  private static final JsonMapper JSON = JsonMapper.shared();

  private final SettingsService settings;
  private final OpsSettingsReader reader;
  private final InstallVersionSource installs;
  private final AuditWriter audit;
  private final JdbcClient jdbc;

  OpsAdminService(
      SettingsService settings,
      OpsSettingsReader reader,
      InstallVersionSource installs,
      AuditWriter audit,
      JdbcClient jdbc) {
    this.settings = settings;
    this.reader = reader;
    this.installs = installs;
    this.audit = audit;
    this.jdbc = jdbc;
  }

  @Transactional(readOnly = true)
  public ConfirmData preview(String key, JsonNode proposed) {
    OpsValidation.validate(key, proposed);
    return confirmData(key, current(key), proposed);
  }

  /**
   * Routes one ops write. A dangerous non-kill-off write without confirm is refused with 409
   * CONFIRM_REQUIRED. A kill-off is applied directly. Anything else goes through SettingsService,
   * which turns critical keys into change requests.
   */
  @Transactional
  public OpsWriteResult write(
      Actor actor, String key, JsonNode proposed, boolean confirm, String stepUpToken) {
    OpsValidation.validate(key, proposed);
    Setting current = current(key);
    ConfirmData data = confirmData(key, current, proposed);
    if (data.dangerous() && !data.killSwitch() && !confirm) {
      throw new ProblemException(
          HttpStatus.CONFLICT,
          "CONFIRM_REQUIRED",
          "dangerous change: review the preview and resend with confirm=true");
    }
    if (ConfirmPolicy.isKillOff(key, proposed)) {
      turnOff(actor, current);
      reader.invalidate();
      return new OpsWriteResult("kill_switch_off", key, null);
    }
    UpdateOutcome outcome = settings.update(actor, key, proposed, stepUpToken);
    reader.invalidate();
    return switch (outcome) {
      case UpdateOutcome.Applied applied -> new OpsWriteResult("applied", key, null);
      case UpdateOutcome.Requested requested ->
          new OpsWriteResult("change_requested", key, requested.request().id());
    };
  }

  private Setting current(String key) {
    if (!OpsKeys.isManaged(key)) {
      throw ProblemException.notFound("not an ops key");
    }
    return settings.list().stream()
        .filter(s -> s.key().equals(key))
        .findFirst()
        .orElseThrow(() -> ProblemException.notFound("setting not found"));
  }

  private ConfirmData confirmData(String key, Setting current, JsonNode proposed) {
    DangerDirection direction = ConfirmPolicy.direction(key, current.value(), proposed);
    boolean killOff = ConfirmPolicy.isKillOff(key, proposed);
    boolean gated = current.critical() && !killOff;
    return new ConfirmData(
        key,
        current.value(),
        proposed,
        current.critical(),
        direction,
        OpsKeys.isKillSwitch(key),
        gated,
        gated || (direction != DangerDirection.NONE && !killOff),
        belowFloor(key, direction, proposed));
  }

  private Long belowFloor(String key, DangerDirection direction, JsonNode proposed) {
    if (direction == DangerDirection.NONE || !OpsKeys.isMinVersion(key)) {
      return null;
    }
    String platform = key.substring(OpsKeys.MIN_VERSION_PREFIX.length());
    OptionalLong count = installs.countBelow(platform, proposed.asString());
    return count.isPresent() ? count.getAsLong() : null;
  }

  private void turnOff(Actor actor, Setting current) {
    jdbc.sql(
            "UPDATE system_settings SET value = CAST(:v AS jsonb), updated_by = :by,"
                + " updated_at = now() WHERE key = :k")
        .param("v", JSON.writeValueAsString(false))
        .param("by", actor.userId())
        .param("k", current.key())
        .update();
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            KILL_OFF_ACTION,
            TARGET_TYPE,
            current.key(),
            null,
            current.value().toString(),
            "false"));
  }
}
