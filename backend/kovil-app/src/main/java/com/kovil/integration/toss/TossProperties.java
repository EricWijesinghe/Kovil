package com.kovil.integration.toss;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Env: KOVIL_TOSS_SECRET_KEY, KOVIL_TOSS_WEBHOOK_SECRET. Test keys only outside prod (ADR-031). */
@ConfigurationProperties("kovil.toss")
public record TossProperties(
    String baseUrl,
    String secretKey,
    String webhookSecret,
    Duration connectTimeout,
    Duration readTimeout) {

  private static final String DEFAULT_BASE_URL = "https://api.tosspayments.com";
  private static final Duration DEFAULT_CONNECT = Duration.ofSeconds(3);
  private static final Duration DEFAULT_READ = Duration.ofSeconds(10);
  private static final String[] SECRET_PREFIXES = {
    "test_sk_", "test_gsk_", "live_sk_", "live_gsk_"
  };

  public TossProperties {
    baseUrl = baseUrl == null || baseUrl.isBlank() ? DEFAULT_BASE_URL : baseUrl;
    secretKey = secretKey == null ? "" : secretKey;
    webhookSecret = webhookSecret == null ? "" : webhookSecret;
    connectTimeout = connectTimeout == null ? DEFAULT_CONNECT : connectTimeout;
    readTimeout = readTimeout == null ? DEFAULT_READ : readTimeout;
    if (!secretKey.isEmpty() && !startsWithKnownPrefix(secretKey)) {
      throw new IllegalArgumentException("kovil.toss.secret-key is not a Toss secret key");
    }
  }

  private static boolean startsWithKnownPrefix(String key) {
    for (String prefix : SECRET_PREFIXES) {
      if (key.startsWith(prefix)) {
        return true;
      }
    }
    return false;
  }
}
