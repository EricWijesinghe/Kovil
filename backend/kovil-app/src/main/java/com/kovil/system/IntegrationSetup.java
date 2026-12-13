package com.kovil.system;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import com.kovil.system.registry.SettingValidator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/**
 * Setup-card first save (developer console). A field whose effective value is empty (no stored
 * value and no env fallback) can be filled once without the 24 h change-request cooldown, so keys
 * can be entered after deploy. DEVELOPER only, with a fresh step-up spent only when the write is
 * allowed, audited. Replacing a stored or env-supplied value, clearing it, toggling a vendor or
 * switching mode always goes through a change request. Payout keys never use this path.
 */
@Service
public class IntegrationSetup {

  static final String INITIALIZED = "integration.field.initialized";
  static final String ALREADY_CONFIGURED = "ALREADY_CONFIGURED";
  static final String REASON = "integration_setup";
  private static final String TARGET_TYPE = "system_setting";
  private static final Set<String> EXCLUDED =
      Set.of(
          "integrations.toss.payout_secret_key",
          "integrations.toss.payout_security_key",
          "integrations.toss.mode");

  /** Env properties adapters fall back to. A set env value means the field is live already. */
  static final Map<String, String> ENV_FALLBACK =
      Map.ofEntries(
          Map.entry("integrations.toss.secret_key", "kovil.toss.secret-key"),
          Map.entry("integrations.toss.webhook_secret", "kovil.toss.webhook-secret"),
          Map.entry("integrations.juso.confm_key", "kovil.juso.confm-key"),
          Map.entry("integrations.solapi.api_key", "kovil.integration.solapi.api-key"),
          Map.entry("integrations.solapi.api_secret", "kovil.integration.solapi.api-secret"),
          Map.entry("integrations.solapi.sender", "kovil.integration.solapi.from"),
          Map.entry("integrations.solapi.pf_id", "kovil.integration.solapi.alimtalk.pf-id"),
          Map.entry("integrations.turnstile.secret_key", "kovil.turnstile.secret-key"),
          Map.entry("integrations.turnstile.site_key", "kovil.turnstile.site-key"),
          Map.entry("integrations.email.from", "kovil.notify.email.from"),
          Map.entry("integrations.email.configuration_set", "kovil.notify.email.configuration-set"),
          Map.entry("integrations.storage.public_base_url", "kovil.media.public-base-url"),
          Map.entry("integrations.push.access_token", "kovil.notify.push.access-token"),
          Map.entry(
              "integrations.delivery_tracker.client_id",
              "kovil.carrier.tracking.delivery-tracker.client-id"),
          Map.entry(
              "integrations.delivery_tracker.client_secret",
              "kovil.carrier.tracking.delivery-tracker.client-secret"));

  /** Result of a setup save. {@code last4} is set for secrets only. */
  public record Saved(String key, boolean secret, String last4) {}

  private final SettingRegistry registry;
  private final SettingsRepository settings;
  private final IntegrationSecrets secrets;
  private final ChangeRequestService changes;
  private final SettingWriter writer;
  private final AuditWriter audit;
  private final StepUpVerifier stepUp;
  private final Environment env;

  IntegrationSetup(
      SettingRegistry registry,
      SettingsRepository settings,
      IntegrationSecrets secrets,
      ChangeRequestService changes,
      SettingWriter writer,
      AuditWriter audit,
      StepUpVerifier stepUp,
      Environment env) {
    this.env = env;
    this.registry = registry;
    this.settings = settings;
    this.secrets = secrets;
    this.changes = changes;
    this.writer = writer;
    this.audit = audit;
    this.stepUp = stepUp;
  }

  @Transactional
  public Saved save(
      Actor actor, String vendorId, String field, JsonNode value, String stepUpToken) {
    // Role first: ADMIN learns nothing about which vendors or fields exist.
    IntegrationService.requireDeveloper(actor);
    SettingSpec spec = resolve(vendorId, field);
    String key = spec.key();
    if (EXCLUDED.contains(key)
        || spec.type() == SettingSpec.Type.BOOL
        || spec.type() == SettingSpec.Type.ENUM) {
      throw locked("this field changes only through a change request");
    }
    String envProperty = ENV_FALLBACK.get(key);
    if (envProperty != null && !env.getProperty(envProperty, "").isBlank()) {
      throw locked("the environment supplies this value; replace it with a change request");
    }
    // Serialises concurrent first saves on the same key.
    Setting current = settings.lockForUpdate(List.of(key)).get(key);
    if (current == null) {
      throw ProblemException.notFound("setting not found");
    }
    if (changes.hasPending(key)) {
      throw ProblemException.conflict(
          ProblemException.ILLEGAL_TRANSITION, "a change request is pending for this field");
    }
    return secrets.isSecret(key)
        ? saveSecret(actor, key, value, stepUpToken)
        : saveText(actor, spec, current, value, stepUpToken);
  }

  private Saved saveSecret(Actor actor, String key, JsonNode value, String stepUpToken) {
    if (secrets.row(key).map(IntegrationSecretRepository.Row::set).orElse(false)) {
      throw locked("a value is stored; replace it with a change request");
    }
    JsonNode prepared = secrets.prepare(key, value);
    if (!prepared.has(IntegrationSecrets.ENVELOPE)) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, SettingsService.VALIDATION, "secret value is required");
    }
    CriticalGuard.requireStepUp(actor, stepUp, stepUpToken);
    secrets.apply(actor, key, prepared, null);
    String last4 = prepared.path(IntegrationSecrets.LAST4).asString();
    audit.append(event(actor, key, IntegrationSecrets.REDACTED));
    return new Saved(key, true, last4);
  }

  private Saved saveText(
      Actor actor, SettingSpec spec, Setting current, JsonNode value, String stepUpToken) {
    if (spec.type() != SettingSpec.Type.TEXT) {
      throw locked("this field changes only through a change request");
    }
    if (!current.value().asString("").isBlank()) {
      throw locked("a value is stored; replace it with a change request");
    }
    if (!value.isString() || value.asString().isBlank()) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, SettingsService.VALIDATION, "value is required");
    }
    JsonNode next = SettingJson.of(value.asString().strip());
    SettingValidator.validate(spec, next);
    CriticalGuard.requireStepUp(actor, stepUp, stepUpToken);
    writer.write(
        actor.userId(),
        actor.highestRole().orElse(null),
        new SettingWrite(spec.key(), spec.group(), current.value(), next, REASON, null));
    audit.append(event(actor, spec.key(), SettingJson.of(Map.of("value", next)).toString()));
    return new Saved(spec.key(), false, null);
  }

  /** Field names are registry suffixes only: no dots, so no reaching into another vendor. */
  private SettingSpec resolve(String vendorId, String field) {
    IntegrationVendor vendor =
        IntegrationVendor.of(vendorId)
            .orElseThrow(() -> ProblemException.notFound("unknown vendor"));
    if (field == null || !field.matches("[a-z0-9_]{1,64}")) {
      throw ProblemException.notFound("unknown field");
    }
    return registry
        .spec(vendor.key(field))
        .orElseThrow(() -> ProblemException.notFound("unknown field"));
  }

  private static ProblemException locked(String detail) {
    return ProblemException.conflict(ALREADY_CONFIGURED, detail);
  }

  private static AuditEvent event(Actor actor, String key, String after) {
    return new AuditEvent(
        actor.userId(),
        actor.highestRole().orElse(null),
        INITIALIZED,
        TARGET_TYPE,
        key,
        null,
        null,
        after);
  }
}
