package com.kovil.system;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.system.IntegrationStatusRepository.LastTest;
import com.kovil.system.api.IntegrationProbe;
import com.kovil.system.api.IntegrationProbe.ProbeResult;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/**
 * Control center view of the integrations group and the Test-connection action. DEVELOPER only;
 * writes never come through here (change requests, or the first-save path in IntegrationSetup).
 */
@Service
public class IntegrationService {

  static final String TESTED = "integration.tested";
  private static final String TARGET_TYPE = "integration";

  /** One registry field. Secrets carry only the mask; {@code value} is null for them. */
  public record Field(
      String key,
      String name,
      String kind,
      boolean required,
      boolean set,
      String last4,
      JsonNode value,
      List<String> choices,
      Instant updatedAt,
      UUID updatedBy) {}

  public record VendorStatus(
      String vendor, String label, String status, LastTest lastTest, List<Field> fields) {}

  public record TestOutcome(boolean ok, String status, String message, Instant checkedAt) {}

  private final SettingRegistry registry;
  private final SettingsService settings;
  private final IntegrationSecrets secrets;
  private final IntegrationStatusRepository statuses;
  private final Map<String, IntegrationProbe> probes;
  private final AuditWriter audit;
  private final Clock clock;

  IntegrationService(
      SettingRegistry registry,
      SettingsService settings,
      IntegrationSecrets secrets,
      IntegrationStatusRepository statuses,
      List<IntegrationProbe> probes,
      AuditWriter audit,
      Clock clock) {
    this.registry = registry;
    this.settings = settings;
    this.secrets = secrets;
    this.statuses = statuses;
    this.probes =
        probes.stream().collect(Collectors.toMap(IntegrationProbe::vendor, Function.identity()));
    this.audit = audit;
    this.clock = clock;
  }

  /** DEVELOPER only: even masked key metadata is hidden from ADMIN. */
  @Transactional(readOnly = true)
  public List<VendorStatus> list(Actor actor) {
    requireDeveloper(actor);
    return Arrays.stream(IntegrationVendor.values()).map(this::view).toList();
  }

  /** One harmless provider call. The result is stored; the value is not. */
  @Transactional
  public TestOutcome test(Actor actor, String vendorId) {
    requireDeveloper(actor);
    IntegrationVendor vendor =
        IntegrationVendor.of(vendorId)
            .orElseThrow(() -> ProblemException.notFound("unknown vendor"));
    ProbeResult result = run(probes.get(vendor.id()));
    Instant now = clock.instant();
    LastTest test = new LastTest(result.ok(), result.message(), now);
    statuses.upsert(vendor.id(), test, actor.userId());
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            TESTED,
            TARGET_TYPE,
            vendor.id(),
            null,
            null,
            "{\"vendor\":\"" + vendor.id() + "\",\"ok\":" + result.ok() + "}"));
    boolean configured = probeConfigured(vendor);
    String status = status(configured, test);
    return new TestOutcome(result.ok(), status, result.message(), now);
  }

  static void requireDeveloper(Actor actor) {
    if (!actor.hasRole(com.kovil.shared.security.Role.DEVELOPER)) {
      throw ProblemException.forbidden("integrations: DEVELOPER only");
    }
  }

  private ProbeResult run(IntegrationProbe probe) {
    if (probe == null) {
      return ProbeResult.notConfigured();
    }
    try {
      return probe.probe();
    } catch (RuntimeException e) {
      // Log the type only: provider messages can echo request data.
      return new ProbeResult(false, "provider error (" + e.getClass().getSimpleName() + ")");
    }
  }

  private VendorStatus view(IntegrationVendor vendor) {
    Optional<LastTest> last = statuses.find(vendor.id());
    boolean configured = probeConfigured(vendor);
    List<Field> fields =
        registry.all().stream()
            .filter(spec -> spec.key().startsWith("integrations." + vendor.id() + "."))
            .map(spec -> field(vendor, spec))
            .toList();
    return new VendorStatus(
        vendor.id(),
        vendor.label(),
        status(configured, last.orElse(null)),
        last.orElse(null),
        fields);
  }

  private Field field(IntegrationVendor vendor, SettingSpec spec) {
    String name = spec.key().substring(("integrations." + vendor.id() + ".").length());
    String kind = kindOf(spec);
    boolean required = vendor.requiredFields().contains(name);
    if (spec.type() == SettingSpec.Type.SECRET_REF) {
      Optional<IntegrationSecretRepository.Row> row = secrets.row(spec.key());
      return new Field(
          spec.key(),
          name,
          kind,
          required,
          row.map(IntegrationSecretRepository.Row::set).orElse(false),
          row.map(IntegrationSecretRepository.Row::last4).orElse(null),
          null,
          null,
          row.map(IntegrationSecretRepository.Row::updatedAt).orElse(null),
          row.map(IntegrationSecretRepository.Row::updatedBy).orElse(null));
    }
    return new Field(
        spec.key(),
        name,
        kind,
        required,
        false,
        null,
        settings.resolve(spec.key()).value(),
        spec.choices(),
        null,
        null);
  }

  private boolean probeConfigured(IntegrationVendor vendor) {
    IntegrationProbe probe = probes.get(vendor.id());
    return probe != null && probe.configured();
  }

  /** DORMANT when disabled or unconfigured; ERROR when the last test failed; else ACTIVE. */
  static String status(boolean configured, LastTest last) {
    if (!configured) {
      return "DORMANT";
    }
    return last != null && !last.ok() ? "ERROR" : "ACTIVE";
  }

  private static String kindOf(SettingSpec spec) {
    return switch (spec.type()) {
      case SECRET_REF -> "SECRET";
      case BOOL -> "BOOL";
      case ENUM -> "ENUM";
      default -> "VALUE";
    };
  }
}
