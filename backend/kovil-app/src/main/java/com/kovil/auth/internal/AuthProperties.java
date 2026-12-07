package com.kovil.auth.internal;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Auth settings. {@code jwtJwk} is the ES256 private key as a JWK JSON document, injected from the
 * secret store (local: env var). TTLs default to the backlog values and can be overridden.
 */
@ConfigurationProperties("kovil.auth")
public record AuthProperties(
    String jwtJwk,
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
    if (jwtJwk == null || jwtJwk.isBlank()) {
      throw new IllegalStateException("kovil.auth.jwt-jwk is required (ES256 private JWK)");
    }
    customerAccessTtl = orDefault(customerAccessTtl, DEFAULT_CUSTOMER_ACCESS);
    staffAccessTtl = orDefault(staffAccessTtl, DEFAULT_STAFF_ACCESS);
    customerRefreshTtl = orDefault(customerRefreshTtl, DEFAULT_CUSTOMER_REFRESH);
    staffRefreshTtl = orDefault(staffRefreshTtl, DEFAULT_STAFF_REFRESH);
    otpTtl = orDefault(otpTtl, DEFAULT_OTP_TTL);
    otpMaxAttempts = otpMaxAttempts == 0 ? DEFAULT_OTP_ATTEMPTS : otpMaxAttempts;
  }

  private static Duration orDefault(Duration value, Duration fallback) {
    return value == null ? fallback : value;
  }
}
