package com.kovil.system;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.SettingSaveResult.Entry;
import com.kovil.system.SettingSaveResult.Outcome;
import com.kovil.system.api.SettingValues;
import com.kovil.system.registry.ResolvedSetting;
import com.kovil.system.registry.SettingCatalog;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/**
 * Settings reads and writes. A save is all-or-nothing: every entry is validated and cross-checked
 * on the post-save state before anything is written. Critical entries are queued as change
 * requests; the rest apply in the same transaction with their history and audit rows.
 */
@Service
public class SettingsService implements SettingValues {

  public static final String VALIDATION = "VALIDATION_FAILED";
  private static final int HISTORY_PAGE = 100;

  private final SettingsRepository settings;
  private final SettingHistoryRepository history;
  private final ChangeRequestService changes;
  private final SettingWriter writer;
  private final SettingRegistry registry;
  private final SettingChangePlanner planner;
  private final SettingRules rules;
  private final StepUpVerifier stepUp;

  SettingsService(
      SettingsRepository settings,
      SettingHistoryRepository history,
      ChangeRequestService changes,
      SettingWriter writer,
      SettingRegistry registry,
      SettingChangePlanner planner,
      SettingRules rules,
      StepUpVerifier stepUp) {
    this.settings = settings;
    this.history = history;
    this.changes = changes;
    this.writer = writer;
    this.registry = registry;
    this.planner = planner;
    this.rules = rules;
    this.stepUp = stepUp;
  }

  @Transactional(readOnly = true)
  public List<Setting> list() {
    return settings.findAll();
  }

  /** Effective value for other slices. Stored row, then env seed, then compiled default. */
  @Transactional(readOnly = true)
  public ResolvedSetting resolve(String key) {
    JsonNode stored = settings.find(key).map(Setting::value).orElse(null);
    return registry.resolve(key, stored);
  }

  /** Boolean effective value for other slices, so they never touch registry types. */
  @Transactional(readOnly = true)
  public boolean resolveBool(String key) {
    return resolve(key).value().asBoolean();
  }

  /** Integral effective value for other slices, so they never touch registry types. */
  @Transactional(readOnly = true)
  /** Text value for a setting, or empty when the stored value is not a string. */
  public String resolveText(String key) {
    JsonNode value = resolve(key).value();
    return value.isString() ? value.asString() : "";
  }

  public double resolveDecimal(String key) {
    return resolve(key).value().asDouble();
  }

  @Override
  public long resolveLong(String key) {
    return resolve(key).value().asLong();
  }

  /** Every spec with its effective value, version and whether this actor may edit it. */
  @Transactional(readOnly = true)
  public List<SettingView> views(Actor actor) {
    Map<String, Setting> rows = toMap(settings.findAll());
    Map<String, Integer> versions = history.latestVersions();
    List<SettingView> out = new ArrayList<>();
    for (SettingSpec spec : registry.all()) {
      Setting row = rows.get(spec.key());
      ResolvedSetting resolved = registry.resolve(spec.key(), row == null ? null : row.value());
      out.add(
          new SettingView(
              spec,
              resolved,
              versions.getOrDefault(spec.key(), 0),
              CriticalGuard.canEdit(actor, spec)));
    }
    return out;
  }

  @Transactional(readOnly = true)
  public List<SettingHistory> history(String key, int limit) {
    requireSpec(key);
    return history.list(key, Math.max(1, Math.min(HISTORY_PAGE, limit)));
  }

  /**
   * Generic writes to a fee-managed key need a fresh step-up, the same as the dedicated fee
   * endpoint.
   */
  public void requireFeeStepUp(Actor actor, String key, String stepUpToken) {
    if (SettingCatalog.FEE_MANAGED.containsKey(key) && !stepUp.consume(actor, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED,
          ProblemException.STEP_UP_REQUIRED,
          "step-up required to change " + key);
    }
  }

  /** Text write for a setting owned by another slice (for example the PG contract rate). */
  @Transactional
  public void setText(Actor actor, String key, String text) {
    if (!SettingCatalog.FEE_MANAGED.containsKey(key)) {
      throw validation("setText is only for fee-managed keys: " + key);
    }
    UpdateOutcome outcome =
        update(actor, key, com.kovil.system.registry.SettingJson.of(text), null);
    if (outcome instanceof UpdateOutcome.Requested) {
      throw new IllegalStateException("fee-managed write unexpectedly queued: " + key);
    }
  }

  /** Single-key write, kept for PUT /{key}. Reports whether it applied or was queued. */
  @Transactional
  public UpdateOutcome update(Actor actor, String key, JsonNode value, String stepUpToken) {
    SettingSaveResult result =
        save(actor, null, new SettingSave(Map.of(key, value), null, false), stepUpToken);
    if (!result.changes().isEmpty() && result.changes().getFirst().outcome() == Outcome.REQUESTED) {
      return new UpdateOutcome.Requested(result.changes().getFirst().changeRequest());
    }
    return new UpdateOutcome.Applied(settings.find(key).orElseThrow());
  }

  /** Group save when {@code group} is non-null: every key must belong to that group. */
  @Transactional
  public SettingSaveResult save(
      Actor actor, String group, SettingSave request, String stepUpToken) {
    if (request.changes() == null || request.changes().isEmpty()) {
      throw validation("changes required");
    }
    request.changes().keySet().forEach(key -> requireGroup(key, group));
    Map<String, Setting> locked = settings.lockForUpdate(rules.lockSet(request.changes().keySet()));
    List<SettingChange> diff = plan(request, locked);
    checkRules(diff, locked);
    if (request.dryRun()) {
      return preview(diff);
    }
    authorize(actor, diff, stepUpToken);
    return commit(actor, diff, request.reason());
  }

  /** Writes a new version carrying the value of an older one. History is never deleted. */
  @Transactional
  public SettingSaveResult rollback(Actor actor, String key, int version, String stepUpToken) {
    requireSpec(key);
    SettingHistory target =
        history
            .find(key, version)
            .orElseThrow(() -> ProblemException.notFound("history version not found"));
    return save(
        actor,
        null,
        new SettingSave(Map.of(key, target.newValue()), "rollback to v" + version, false),
        stepUpToken);
  }

  private List<SettingChange> plan(SettingSave request, Map<String, Setting> locked) {
    try {
      return planner.plan(request.changes(), locked);
    } catch (IllegalArgumentException e) {
      throw validation(e.getMessage());
    }
  }

  private void checkRules(List<SettingChange> diff, Map<String, Setting> locked) {
    try {
      rules.check(diff, locked);
    } catch (IllegalArgumentException e) {
      throw validation(e.getMessage());
    }
  }

  private void authorize(Actor actor, List<SettingChange> diff, String stepUpToken) {
    for (SettingChange change : diff) {
      if (!change.critical() && !CriticalGuard.canEdit(actor, change.spec())) {
        throw ProblemException.forbidden(change.key() + ": not editable by this role");
      }
    }
    if (diff.stream().anyMatch(SettingChange::critical)) {
      CriticalGuard.require(actor, stepUp, stepUpToken);
    } else if (diff.stream().anyMatch(SettingChange::dangerous)) {
      CriticalGuard.requireStepUp(actor, stepUp, stepUpToken);
    }
  }

  private SettingSaveResult commit(Actor actor, List<SettingChange> diff, String reason) {
    Role role = actor.highestRole().orElse(null);
    List<Entry> out = new ArrayList<>();
    for (SettingChange change : diff) {
      if (change.critical()) {
        ChangeRequest cr = changes.enqueue(actor, change.key(), change.newStored(), null);
        out.add(entry(change, Outcome.REQUESTED, null, cr));
      } else {
        int version = writer.write(actor.userId(), role, toWrite(change, reason, null));
        out.add(entry(change, Outcome.APPLIED, version, null));
      }
    }
    return new SettingSaveResult(false, out);
  }

  private SettingSaveResult preview(List<SettingChange> diff) {
    List<Entry> out = new ArrayList<>();
    for (SettingChange change : diff) {
      out.add(entry(change, Outcome.PREVIEW, null, null));
    }
    return new SettingSaveResult(true, out);
  }

  static SettingWrite toWrite(SettingChange change, String reason, UUID crId) {
    return new SettingWrite(
        change.key(), change.spec().group(), change.oldStored(), change.newStored(), reason, crId);
  }

  private static Entry entry(
      SettingChange change, Outcome outcome, Integer version, ChangeRequest cr) {
    SettingSpec spec = change.spec();
    return new Entry(
        change.key(),
        change.oldEffective(),
        change.newEffective(),
        spec.dangerDirection(),
        spec.applies(),
        change.critical(),
        change.dangerous(),
        outcome,
        version,
        cr);
  }

  private void requireSpec(String key) {
    registry.spec(key).orElseThrow(() -> ProblemException.notFound("setting not found"));
  }

  private void requireGroup(String key, String group) {
    SettingSpec spec =
        registry.spec(key).orElseThrow(() -> ProblemException.notFound("setting not found"));
    if (group != null && !group.equals(spec.group())) {
      throw validation(key + ": not in group " + group);
    }
  }

  static ProblemException validation(String detail) {
    return new ProblemException(HttpStatus.BAD_REQUEST, VALIDATION, detail);
  }

  private static Map<String, Setting> toMap(List<Setting> rows) {
    return rows.stream().collect(Collectors.toMap(Setting::key, s -> s));
  }
}
