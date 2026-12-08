package com.kovil.auth.internal;

import com.kovil.auth.api.OtpChannel;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccounts;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Step-up re-auth: a valid TOTP code, or for accounts without TOTP an OTP sent to the caller's own
 * email or phone, mints a 5 min opaque token bound to the caller. Only its SHA-256 is stored.
 * Passkey proof will issue the same token later.
 */
@Service
public class StepUpService implements StepUpVerifier {

  static final Duration TTL = Duration.ofMinutes(5);
  private static final int TOKEN_BYTES = 32;

  private final StaffLoginService staff;
  private final StepUpGrantRepository grants;
  private final IdentityRepository identities;
  private final OtpService otp;
  private final UserAccounts accounts;
  private final RateLimiter limiter;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  StepUpService(
      StaffLoginService staff,
      StepUpGrantRepository grants,
      IdentityRepository identities,
      OtpService otp,
      UserAccounts accounts,
      RateLimiter limiter,
      Clock clock) {
    this.staff = staff;
    this.grants = grants;
    this.identities = identities;
    this.otp = otp;
    this.accounts = accounts;
    this.limiter = limiter;
    this.clock = clock;
  }

  /** Sends a step-up OTP to the caller's own contact. Only for accounts without TOTP. */
  public void sendOtp(Actor actor, OtpChannel channel, ClientInfo info) {
    refuseFinanceOtp(actor);
    if (identities.hasTotp(actor.userId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "TOTP is enrolled; use its code");
    }
    String destination = contactOf(actor.userId(), channel).orElseThrow(StepUpService::noContact);
    otp.send(channel, destination, info);
  }

  public AuthDtos.StepUpToken issue(Actor actor, String code, OtpChannel channel) {
    limiter.consume("stepup:" + actor.userId(), AuthRateLimits.STEP_UP);
    boolean totp = identities.hasTotp(actor.userId());
    if (!totp) {
      refuseFinanceOtp(actor);
    }
    if (totp) {
      if (!staff.verifyTotp(actor.userId(), code)) {
        throw invalidCredentials();
      }
    } else {
      verifyOtp(actor.userId(), channel, code);
    }
    return mint(actor.userId());
  }

  /** ADR-056 / M-48: finance step-up is TOTP only. Email and SMS OTP are refused for FINANCE. */
  private static void refuseFinanceOtp(Actor actor) {
    if (actor.hasRole(Role.FINANCE)) {
      throw ProblemException.forbidden("finance step-up requires TOTP");
    }
  }

  private void verifyOtp(long userId, OtpChannel channel, String code) {
    if (channel == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "channel required without TOTP");
    }
    String destination = contactOf(userId, channel).orElseThrow(StepUpService::noContact);
    otp.verify(channel, destination, code);
  }

  private Optional<String> contactOf(long userId, OtpChannel channel) {
    return channel == OtpChannel.EMAIL ? accounts.ownEmail(userId) : accounts.ownPhone(userId);
  }

  private AuthDtos.StepUpToken mint(long userId) {
    byte[] raw = new byte[TOKEN_BYTES];
    random.nextBytes(raw);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    Instant expiresAt = clock.instant().plus(TTL);
    grants.insert(sha256(token), userId, expiresAt);
    return new AuthDtos.StepUpToken(token, expiresAt);
  }

  private static ApiException invalidCredentials() {
    return new ApiException(
        HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid credentials");
  }

  private static ApiException noContact() {
    return new ApiException(
        HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "No contact on file for that channel");
  }

  @Override
  public boolean consume(Actor actor, String token) {
    if (token == null || token.isBlank()) {
      return false;
    }
    return grants.consume(sha256(token), actor.userId(), clock.instant());
  }

  static byte[] sha256(String token) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }
}
