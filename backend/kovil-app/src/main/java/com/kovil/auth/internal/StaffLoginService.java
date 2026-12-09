package com.kovil.auth.internal;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Staff login: challenge, then passkey (preferred) or TOTP. Challenges live in memory for 5 min and
 * allow 5 attempts each. shortcut: challenges are per instance; move them to Postgres or Redis
 * before running more than one replica.
 */
@Service
public class StaffLoginService {

  static final int MAX_CHALLENGE_ATTEMPTS = 5;
  static final Duration CHALLENGE_TTL = Duration.ofMinutes(5);
  private static final long MAX_CHALLENGES = 10_000L;

  private record Challenge(Long userId, AtomicInteger attempts, byte[] passkeyChallenge) {}

  private final UserAccounts accounts;
  private final IdentityRepository identities;
  private final FieldCipher cipher;
  private final TurnstileVerifier turnstile;
  private final RateLimiter limiter;
  private final SessionService sessions;
  private final LoginEvents events;
  private final Clock clock;
  private final PasskeyService passkeys;
  private final Cache<String, Challenge> challenges =
      Caffeine.newBuilder().maximumSize(MAX_CHALLENGES).expireAfterWrite(CHALLENGE_TTL).build();

  StaffLoginService(
      UserAccounts accounts,
      IdentityRepository identities,
      FieldCipher cipher,
      TurnstileVerifier turnstile,
      RateLimiter limiter,
      SessionService sessions,
      LoginEvents events,
      Clock clock,
      PasskeyService passkeys) {
    this.accounts = accounts;
    this.identities = identities;
    this.cipher = cipher;
    this.turnstile = turnstile;
    this.limiter = limiter;
    this.sessions = sessions;
    this.events = events;
    this.clock = clock;
    this.passkeys = passkeys;
  }

  /** Same shape for every email, so the response does not reveal whether staff access exists. */
  public AuthDtos.LoginChallenge challenge(String email, String turnstileToken, ClientInfo info) {
    limiter.consume(info.ip(), AuthRateLimits.STAFF_CHALLENGE);
    turnstile.verify(turnstileToken, info.ip());
    Long userId = staffWithTotp(UserAccounts.normalizeEmail(email)).orElse(null);
    String challengeId = Ids.newUuidV7().toString();
    byte[] passkeyChallenge = PasskeyCeremony.newChallenge();
    challenges.put(challengeId, new Challenge(userId, new AtomicInteger(), passkeyChallenge));
    Object passkey = passkeys.enabled() ? passkeys.requestOptions(passkeyChallenge) : null;
    return new AuthDtos.LoginChallenge(challengeId, passkey, true);
  }

  public AuthDtos.Session completePasskey(
      String challengeId, AuthDtos.WebAuthnCredential credential, ClientInfo info) {
    Challenge challenge = challenges.getIfPresent(challengeId);
    if (challenge == null) {
      throw invalid();
    }
    if (challenge.attempts().incrementAndGet() > MAX_CHALLENGE_ATTEMPTS) {
      throw new ApiException(
          HttpStatus.TOO_MANY_REQUESTS, ErrorCode.OTP_LOCKED, "Too many attempts");
    }
    long userId = passkeys.authenticate(challenge.passkeyChallenge(), credential);
    UserAccount user =
        accounts
            .findById(userId)
            .filter(u -> u.status() == UserStatus.ACTIVE && isStaff(u))
            .orElseThrow(StaffLoginService::invalid);
    challenges.invalidate(challengeId);
    return sessions.start(user, LoginEvents.Method.PASSKEY, info);
  }

  public AuthDtos.Session completeTotp(String challengeId, String code, ClientInfo info) {
    Challenge challenge = challenges.getIfPresent(challengeId);
    if (challenge == null || challenge.userId() == null) {
      throw invalid();
    }
    if (challenge.attempts().incrementAndGet() > MAX_CHALLENGE_ATTEMPTS) {
      throw new ApiException(
          HttpStatus.TOO_MANY_REQUESTS, ErrorCode.OTP_LOCKED, "Too many attempts");
    }
    UserAccount user =
        accounts.findById(challenge.userId()).orElseThrow(StaffLoginService::invalid);
    // A recovery code is the fallback for a lost authenticator; each one works once.
    if (!verifyTotp(user.id(), code)
        && !identities.consumeRecoveryCode(user.id(), StaffRecoveryCodes.hash(code))) {
      events.record(user.id(), LoginEvents.Method.TOTP, LoginEvents.Outcome.FAILURE, info);
      throw invalid();
    }
    challenges.invalidate(challengeId);
    return sessions.start(user, LoginEvents.Method.TOTP, info);
  }

  public AuthDtos.AdminMe adminMe(UUID publicId) {
    UserAccount user = accounts.require(publicId);
    return new AuthDtos.AdminMe(
        user.publicId(),
        user.displayName(),
        user.roles().stream().sorted().toList(),
        identities.hasTotp(user.id()));
  }

  private Optional<Long> staffWithTotp(String email) {
    return accounts
        .findByEmail(email)
        .filter(u -> u.status() == UserStatus.ACTIVE && isStaff(u))
        .filter(u -> identities.hasTotp(u.id()))
        .map(UserAccount::id);
  }

  boolean verifyTotp(long userId, String code) {
    Optional<IdentityRepository.TotpIdentity> totp = identities.findTotp(userId);
    if (totp.isEmpty()) {
      return false;
    }
    byte[] key = Base64.getDecoder().decode(cipher.decrypt(totp.get().secretEnc()));
    long step = TotpVerifier.matchingStep(key, code, clock.instant());
    return step >= 0 && identities.advanceTotpStep(totp.get().id(), step);
  }

  static boolean isStaff(UserAccount user) {
    return user.roles().stream()
        .anyMatch(r -> r == Role.STAFF || r == Role.ADMIN || r == Role.DEVELOPER);
  }

  private static ApiException invalid() {
    return new ApiException(
        HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid credentials");
  }
}
