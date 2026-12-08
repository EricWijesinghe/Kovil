package com.kovil.integration.solapi.internal;

import com.kovil.system.api.IntegrationCredentials;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * SOLAPI credentials: control center first, env fallback second. Empty when disabled or incomplete,
 * which makes both SOLAPI channels dormant instead of failing the boot.
 */
@Component
class SolapiSettings {

  static final String VENDOR = "solapi";
  static final String API_KEY = "integrations.solapi.api_key";
  static final String API_SECRET = "integrations.solapi.api_secret";
  static final String SENDER = "integrations.solapi.sender";
  static final String PF_ID = "integrations.solapi.pf_id";

  /** Everything a SOLAPI call needs. */
  record Keys(String apiKey, String apiSecret, String sender) {}

  private final IntegrationCredentials credentials;
  private final String envApiKey;
  private final String envApiSecret;
  private final String envSender;
  private final String envPfId;

  SolapiSettings(
      IntegrationCredentials credentials,
      @Value("${kovil.integration.solapi.api-key:}") String envApiKey,
      @Value("${kovil.integration.solapi.api-secret:}") String envApiSecret,
      @Value("${kovil.integration.solapi.from:}") String envSender,
      @Value("${kovil.integration.solapi.alimtalk.pf-id:}") String envPfId) {
    this.credentials = credentials;
    this.envApiKey = envApiKey;
    this.envApiSecret = envApiSecret;
    this.envSender = envSender;
    this.envPfId = envPfId;
  }

  Optional<Keys> keys() {
    if (!credentials.enabled(VENDOR)) {
      return Optional.empty();
    }
    Optional<String> apiKey = credentials.secret(API_KEY).or(() -> nonBlank(envApiKey));
    Optional<String> apiSecret = credentials.secret(API_SECRET).or(() -> nonBlank(envApiSecret));
    Optional<String> sender = credentials.text(SENDER).or(() -> nonBlank(envSender));
    if (apiKey.isEmpty() || apiSecret.isEmpty() || sender.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(new Keys(apiKey.get(), apiSecret.get(), sender.get()));
  }

  Optional<String> pfId() {
    return credentials.text(PF_ID).or(() -> nonBlank(envPfId));
  }

  boolean configured() {
    return keys().isPresent();
  }

  static Optional<String> nonBlank(String value) {
    return value == null || value.isBlank() ? Optional.empty() : Optional.of(value);
  }
}
