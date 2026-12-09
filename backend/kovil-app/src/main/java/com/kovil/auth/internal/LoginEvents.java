package com.kovil.auth.internal;

import java.time.Clock;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Append-only record of every auth attempt, including unknown emails (user id null). Feeds risk
 * checks.
 */
@Component
class LoginEvents {

  enum Method {
    PASSWORD,
    EMAIL_OTP,
    PHONE_OTP,
    TOTP,
    PASSKEY,
    REFRESH,
    KAKAO_OIDC,
    GOOGLE_OIDC,
    APPLE_OIDC
  }

  enum Outcome {
    SUCCESS,
    FAILURE,
    LOCKED,
    REUSE_DETECTED
  }

  private final JdbcClient jdbc;
  private final Clock clock;

  LoginEvents(JdbcClient jdbc, Clock clock) {
    this.jdbc = jdbc;
    this.clock = clock;
  }

  void record(Long userId, Method method, Outcome outcome, ClientInfo info) {
    Instant now = clock.instant();
    jdbc.sql(
            """
            INSERT INTO login_events (user_id, method, outcome, ip, device_id, user_agent, created_at)
            VALUES (:userId, :method, :outcome, :ip, :deviceId, :userAgent, :now)
            """)
        .param("userId", userId)
        .param("method", method.name())
        .param("outcome", outcome.name())
        .param("ip", info.ip())
        .param("deviceId", info.deviceId())
        .param("userAgent", info.userAgent())
        .param("now", java.sql.Timestamp.from(now))
        .update();
  }
}
