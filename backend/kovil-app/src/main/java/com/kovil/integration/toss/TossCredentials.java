package com.kovil.integration.toss;

import com.kovil.system.api.IntegrationCredentials;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Toss keys for every Toss adapter: control center first, env fallback second. Unset means dormant,
 * not a startup error. A stored secret key must match the configured mode.
 */
@Component
public class TossCredentials {

  public static final String SECRET_KEY = "integrations.toss.secret_key";
  public static final String WEBHOOK_SECRET = "integrations.toss.webhook_secret";
  private static final String MODE = "integrations.toss.mode";
  private static final String VENDOR = "toss";
  private static final String LIVE_PREFIX = "live_";

  private final IntegrationCredentials credentials;
  private final TossProperties properties;

  public TossCredentials(IntegrationCredentials credentials, TossProperties properties) {
    this.credentials = credentials;
    this.properties = properties;
  }

  public boolean enabled() {
    return credentials.enabled(VENDOR);
  }

  /**
   * Secret key for payments and cash receipts. Throws IllegalStateException when a stored key does
   * not match the configured mode.
   */
  public Optional<String> secretKey() {
    Optional<String> stored = credentials.secret(SECRET_KEY);
    if (stored.isEmpty()) {
      return nonEmpty(properties.secretKey());
    }
    boolean live = stored.get().startsWith(LIVE_PREFIX);
    if (live != "live".equals(credentials.text(MODE).orElse("test"))) {
      throw new IllegalStateException("Toss key does not match mode");
    }
    return stored;
  }

  public Optional<String> webhookSecret() {
    Optional<String> stored = credentials.secret(WEBHOOK_SECRET);
    return stored.isPresent() ? stored : nonEmpty(properties.webhookSecret());
  }

  static Optional<String> nonEmpty(String value) {
    return value == null || value.isEmpty() ? Optional.empty() : Optional.of(value);
  }
}
