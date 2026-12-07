package com.kovil.integration.juso.internal;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * juso settings. confmKey comes from the environment only and is masked in toString so records
 * printed by a debugger or logger never expose it.
 */
@ConfigurationProperties("kovil.juso")
public record JusoProperties(
    String baseUrl,
    String confmKey,
    Duration connectTimeout,
    Duration readTimeout,
    int maxAttempts,
    Duration backoff) {

  public JusoProperties {
    if (baseUrl == null || baseUrl.isBlank()) {
      throw new IllegalStateException("kovil.juso.base-url is required");
    }
    // shortcut: loopback http allowed for local stubs and tests only, drop once stubs use TLS
    boolean loopback =
        baseUrl.startsWith("http://127.0.0.1:") || baseUrl.startsWith("http://localhost:");
    if (!baseUrl.startsWith("https://") && !loopback) {
      throw new IllegalStateException(
          "kovil.juso.base-url must be https (confmKey is sent in the query)");
    }
    if (confmKey == null || confmKey.isBlank()) {
      throw new IllegalStateException("kovil.juso.confm-key is required");
    }
    if (maxAttempts < 1 || maxAttempts > 5) {
      throw new IllegalStateException("kovil.juso.max-attempts must be 1..5");
    }
    if (connectTimeout == null || readTimeout == null || backoff == null) {
      throw new IllegalStateException("kovil.juso timeouts and backoff are required");
    }
  }

  @Override
  public String toString() {
    return "JusoProperties[baseUrl=" + baseUrl + ", confmKey=****]";
  }
}
