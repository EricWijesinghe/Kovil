package com.kovil.auth.internal;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Step-up re-auth: a valid TOTP code mints a 5 min opaque token bound to the caller. Only its
 * SHA-256 is stored. Passkey proof will issue the same token later.
 */
@Service
public class StepUpService implements StepUpVerifier {

  static final Duration TTL = Duration.ofMinutes(5);
  private static final int TOKEN_BYTES = 32;

  private final StaffLoginService staff;
  private final StepUpGrantRepository grants;
  private final RateLimiter limiter;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  StepUpService(
      StaffLoginService staff, StepUpGrantRepository grants, RateLimiter limiter, Clock clock) {
    this.staff = staff;
    this.grants = grants;
    this.limiter = limiter;
    this.clock = clock;
  }

  public AuthDtos.StepUpToken issue(Actor actor, String code) {
    limiter.consume("stepup:" + actor.userId(), AuthRateLimits.STEP_UP);
    if (!staff.verifyTotp(actor.userId(), code)) {
      throw new ApiException(
          HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid credentials");
    }
    byte[] raw = new byte[TOKEN_BYTES];
    random.nextBytes(raw);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    Instant expiresAt = clock.instant().plus(TTL);
    grants.insert(sha256(token), actor.userId(), expiresAt);
    return new AuthDtos.StepUpToken(token, expiresAt);
  }

  @Override
  public boolean isSatisfied(Actor actor, String token) {
    if (token == null || token.isBlank()) {
      return false;
    }
    return grants.isValid(sha256(token), actor.userId(), clock.instant());
  }

  static byte[] sha256(String token) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }
}
