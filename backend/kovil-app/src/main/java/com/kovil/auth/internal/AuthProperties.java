package com.kovil.auth.internal;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Auth settings. {@code jwtJwk} is the ES256 key as a JWK or JWK Set JSON document (local: env
 * var). {@code jwtJwkSecretId} names a Secrets Manager secret with the same document and wins when
 * set. TTLs default to the backlog values and can be overridden.
 */
@ConfigurationProperties("kovil.auth")
public record AuthProperties(
    String jwtJwk,
    String jwtJwkSecretId,
    Duration customerAccessTtl,
    Duration staffAccessTtl,
    Duration customerRefreshTtl,
    Duration staffRefreshTtl,
    Duration otpTtl,
    int otpMaxAttempts) {

  static final Duration DEFAULT_CUSTOMER_ACCESS = Duration.ofMinutes(15);
  static final Duration DEFAULT_STAFF_ACCESS = Duration.ofMinutes(5);
  static final Duration DEFAULT_CUSTOMER_REFRESH = Duration.ofDays(30);
  static final Duration DEFAULT_STAFF_REFRESH = Duration.ofHours(8);
  static final Duration DEFAULT_OTP_TTL = Duration.ofMinutes(5);
  static final int DEFAULT_OTP_ATTEMPTS = 5;

  public AuthProperties {
    jwtJwkSecretId = jwtJwkSecretId == null ? "" : jwtJwkSecretId.strip();
    if (isBlank(jwtJwkSecretId) && isBlank(jwtJwk)) {
      throw new IllegalStateException("kovil.auth.jwt-jwk or jwt-jwk-secret-id is required");
    }
    customerAccessTtl = orDefault(customerAccessTtl, DEFAULT_CUSTOMER_ACCESS);
    staffAccessTtl = orDefault(staffAccessTtl, DEFAULT_STAFF_ACCESS);
    customerRefreshTtl = orDefault(customerRefreshTtl, DEFAULT_CUSTOMER_REFRESH);
    staffRefreshTtl = orDefault(staffRefreshTtl, DEFAULT_STAFF_REFRESH);
    otpTtl = orDefault(otpTtl, DEFAULT_OTP_TTL);
    otpMaxAttempts = otpMaxAttempts == 0 ? DEFAULT_OTP_ATTEMPTS : otpMaxAttempts;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private static Duration orDefault(Duration value, Duration fallback) {
    return value == null ? fallback : value;
  }
}
