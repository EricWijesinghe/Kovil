package com.kovil.system;

import com.kovil.shared.crypto.SecretSealer;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.system.live.ConfigEpoch;
import com.kovil.system.live.ConfigStreamHub;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Encrypted store for integration secrets (spec 2.18). A secret is written from an applied change
 * request or a first-time setup save, as a {@link SecretSealer} envelope (per-secret data key
 * wrapped by the KEK, bound to the setting key); plaintext exists in memory for one request and is
 * never stored, audited or returned. Reads go through a short cache.
 */
@Component
public class IntegrationSecrets {

  /** Audit and response placeholder. Never the value. */
  public static final String REDACTED = "{\"redacted\":true}";

  static final String ENVELOPE = "envelope";
  static final String CLEARED = "cleared";
  static final String LAST4 = "last4";
  static final String TOSS_SECRET_KEY = "integrations.toss.secret_key";
  static final String TOSS_MODE = "integrations.toss.mode";
  static final String TOSS_LIVE_PREFIX = "live_";
  static final String TOSS_TEST_PREFIX = "test_";

  // Backstop only: the epoch watcher clears the cache on every change, on every instance.
  static final Duration CACHE_TTL = Duration.ofSeconds(30);

  private static final int MAX_LENGTH = 512;
  private static final int MASK_CHARS = 4;
  private static final int MIN_LENGTH_FOR_LAST4 = 12;
  static final String TURNSTILE_SECRET_KEY = "integrations.turnstile.secret_key";
  // Cloudflare's published always-pass / always-fail / spent-token test secrets.
  private static final java.util.regex.Pattern TURNSTILE_TEST_SECRET =
      java.util.regex.Pattern.compile("^[123]x0{31}AA$");
  private static final org.slf4j.Logger LOG =
      org.slf4j.LoggerFactory.getLogger(IntegrationSecrets.class);

  private final SecretSealer sealer;
  private final IntegrationSecretRepository rows;
  private final ConfigEpoch epoch;
  private final SettingRegistry registry;
  private final SettingsRepository settings;
  private final Clock clock;
  private final Map<String, Cached> cache = new ConcurrentHashMap<>();

  private record Cached(Optional<String> value, Instant expires) {}

  IntegrationSecrets(
      SecretSealer sealer,
      IntegrationSecretRepository rows,
      ConfigEpoch epoch,
      SettingRegistry registry,
      SettingsRepository settings,
      Clock clock,
      ConfigStreamHub hub) {
    this.sealer = sealer;
    this.rows = rows;
    this.epoch = epoch;
    this.registry = registry;
    this.settings = settings;
    this.clock = clock;
    hub.onChange(cache::clear);
  }

  public boolean isSecret(String key) {
    return registry.spec(key).map(s -> s.type() == SettingSpec.Type.SECRET_REF).orElse(false);
  }

  /**
   * Builds the change-request value for a secret write. Empty string clears. The envelope is the
   * only thing that is persisted with the request.
   */
  JsonNode prepare(String key, JsonNode value) {
    if (!value.isString()) {
      throw validation("secret value must be a string");
    }
    String raw = value.asString().strip();
    if (raw.isEmpty()) {
      return SettingJson.of(Map.of(CLEARED, true));
    }
    checkShape(key, raw);
    byte[] envelope = sealer.seal(key, raw);
    return SettingJson.of(
        Map.of(
            ENVELOPE, Base64.getEncoder().encodeToString(envelope),
            LAST4, last4(raw)));
  }

  /** Writes an applied change. Caller holds the change request transition. */
  void apply(Actor actor, String key, JsonNode proposed, UUID changeRequestId) {
    byte[] envelope =
        proposed.has(ENVELOPE)
            ? Base64.getDecoder().decode(proposed.path(ENVELOPE).asString())
            : null;
    String last4 = envelope == null ? null : proposed.path(LAST4).asString();
    rows.upsert(key, envelope, last4, actor.userId());
    cache.remove(key);
    epoch.bump(key);
  }

  /**
   * Decrypted value for adapters, or empty when unset. Plaintext never leaves the process. An
   * envelope that no longer opens (KEK lost or tampered row) is logged by key only and reads as
   * empty, so adapters fall back to env instead of failing every request.
   */
  public Optional<String> secret(String key) {
    Instant now = clock.instant();
    Cached hit = cache.get(key);
    if (hit != null && hit.expires().isAfter(now)) {
      return hit.value();
    }
    Optional<String> value =
        rows.find(key).map(IntegrationSecretRepository.Row::envelope).flatMap(e -> open(key, e));
    cache.put(key, new Cached(value, now.plus(CACHE_TTL)));
    return value;
  }

  private Optional<String> open(String key, byte[] envelope) {
    try {
      return Optional.of(sealer.open(key, envelope));
    } catch (IllegalStateException | IllegalArgumentException e) {
      LOG.error(
          "integration secret unreadable key={} reason={}", key, e.getClass().getSimpleName());
      return Optional.empty();
    }
  }

  /**
   * Re-seals every stored envelope that is legacy (v1, no owner binding) or under an old KEK, so a
   * rotation finishes without manual steps. Runs once per instance at startup; compare-and-swap
   * makes concurrent instances safe. Values and last4 never change.
   */
  @EventListener(ApplicationReadyEvent.class)
  public int resealStale() {
    int done = 0;
    for (IntegrationSecretRepository.Row row : rows.listSet()) {
      if (sealer.isCurrent(row.envelope())) {
        continue;
      }
      Optional<String> plain = open(row.key(), row.envelope());
      if (plain.isPresent()
          && rows.rewrap(row.key(), sealer.seal(row.key(), plain.get()), row.envelope())) {
        done++;
      }
    }
    if (done > 0) {
      LOG.info("integration secrets re-sealed count={}", done);
    }
    return done;
  }

  /** Whether a value is stored for this key; the value itself is never exposed. */
  Optional<IntegrationSecretRepository.Row> row(String key) {
    return rows.find(key);
  }

  /** Mode check for the Toss secret: a DB-sourced key must match the configured mode. */
  void checkTossMode(String raw) {
    String mode = mode();
    String want = "live".equals(mode) ? TOSS_LIVE_PREFIX : TOSS_TEST_PREFIX;
    if (!raw.startsWith(want)) {
      throw validation("Toss secret key does not match mode " + mode);
    }
  }

  /**
   * Read straight from the repository: SettingsService depends on ChangeRequestService, so no
   * cycle.
   */
  private String mode() {
    JsonNode stored =
        settings
            .find(TOSS_MODE)
            .map(Setting::value)
            .orElseGet(() -> registry.spec(TOSS_MODE).orElseThrow().defaultValue());
    return stored.asString("test");
  }

  private void checkShape(String key, String raw) {
    if (raw.length() > MAX_LENGTH || raw.chars().anyMatch(Character::isWhitespace)) {
      throw validation("secret value must be one token up to 512 characters");
    }
    if (TURNSTILE_SECRET_KEY.equals(key) && TURNSTILE_TEST_SECRET.matcher(raw).matches()) {
      throw validation("Cloudflare test secrets are not accepted");
    }
    if (TOSS_SECRET_KEY.equals(key)) {
      checkTossMode(raw);
    }
  }

  /** Last four characters, only for values long enough that four reveal little. */
  static String last4(String raw) {
    return raw.length() < MIN_LENGTH_FOR_LAST4 ? "" : raw.substring(raw.length() - MASK_CHARS);
  }

  private static ProblemException validation(String detail) {
    return new ProblemException(HttpStatus.BAD_REQUEST, SettingsService.VALIDATION, detail);
  }
}
