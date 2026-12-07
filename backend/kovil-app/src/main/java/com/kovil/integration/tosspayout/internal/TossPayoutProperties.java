package com.kovil.integration.tosspayout.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Env: KOVIL_TOSS_PAYOUT_SECRET_KEY (Basic auth), KOVIL_TOSS_PAYOUT_SECURITY_KEY (64 hex, JWE).
 * Missing keys are not a startup error: the adapter refuses every call (fail closed).
 */
@ConfigurationProperties("kovil.toss-payout")
public record TossPayoutProperties(String baseUrl, String secretKey, String securityKey) {

  static final String DEFAULT_BASE_URL = "https://api.tosspayments.com";

  public TossPayoutProperties {
    baseUrl = baseUrl == null || baseUrl.isBlank() ? DEFAULT_BASE_URL : baseUrl;
    secretKey = secretKey == null ? "" : secretKey;
    securityKey = securityKey == null ? "" : securityKey;
  }

  public boolean configured() {
    return !secretKey.isBlank() && !securityKey.isBlank();
  }
}
