package com.kovil.integration.carrier.internal;

import com.kovil.system.api.IntegrationCredentials;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Delivery Tracker API key pair, read per call: developer console first, env second, so keys can be
 * entered after deploy. The console toggle {@code integrations.delivery_tracker.enabled} turns the
 * provider off even when env keys exist.
 */
@Component
class DeliveryTrackerKeys {

  static final String VENDOR = "delivery_tracker";
  static final String CLIENT_ID = "integrations.delivery_tracker.client_id";
  static final String CLIENT_SECRET = "integrations.delivery_tracker.client_secret";

  private final DeliveryTrackerProperties properties;
  private final IntegrationCredentials credentials;

  DeliveryTrackerKeys(DeliveryTrackerProperties properties, IntegrationCredentials credentials) {
    this.properties = properties;
    this.credentials = credentials;
  }

  boolean configured() {
    return credentials.enabled(VENDOR) && !clientId().isBlank() && !clientSecret().isBlank();
  }

  /** {@code TRACKQL-API-KEY id:secret}; callers check {@link #configured()} first. */
  String authHeader() {
    return "TRACKQL-API-KEY " + clientId() + ":" + clientSecret();
  }

  private String clientId() {
    return credentials.text(CLIENT_ID).or(() -> nonBlank(properties.clientId())).orElse("");
  }

  private String clientSecret() {
    return credentials
        .secret(CLIENT_SECRET)
        .or(() -> nonBlank(properties.clientSecret()))
        .orElse("");
  }

  private static Optional<String> nonBlank(String value) {
    return value == null || value.isBlank() ? Optional.empty() : Optional.of(value);
  }
}
