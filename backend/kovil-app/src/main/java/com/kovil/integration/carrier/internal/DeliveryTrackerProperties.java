package com.kovil.integration.carrier.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Env: DELIVERY_TRACKER_CLIENT_ID / DELIVERY_TRACKER_CLIENT_SECRET (TRACKQL-API-KEY). Missing keys
 * are not a startup error: the adapter refuses every call (fail closed).
 */
@ConfigurationProperties("kovil.carrier.tracking.delivery-tracker")
public record DeliveryTrackerProperties(
    String baseUrl, String clientId, String clientSecret, Integer maxCallsPerMinute) {

  static final String DEFAULT_BASE_URL = "https://apis.tracker.delivery/graphql";
  static final int DEFAULT_CALLS_PER_MINUTE = 60;

  public DeliveryTrackerProperties {
    baseUrl = baseUrl == null || baseUrl.isBlank() ? DEFAULT_BASE_URL : baseUrl;
    clientId = clientId == null ? "" : clientId;
    clientSecret = clientSecret == null ? "" : clientSecret;
    maxCallsPerMinute =
        maxCallsPerMinute == null || maxCallsPerMinute <= 0
            ? DEFAULT_CALLS_PER_MINUTE
            : maxCallsPerMinute;
  }

  public boolean configured() {
    return !clientId.isBlank() && !clientSecret.isBlank();
  }
}
