package com.kovil.auth.internal;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Email plus password. Five consecutive failures lock the password identity for 15 minutes. */
@Service
public class PasswordAuthService {

  private static final Logger LOG = LoggerFactory.getLogger(PasswordAuthService.class);
  static final int MAX_FAILURES = 5;
  static final Duration LOCK_FOR = Duration.ofMinutes(15);

  private final UserAccounts accounts;
  private final IdentityRepository identities;
  private final PasswordEncoder encoder;
  private final BreachedPasswordChecker breached;
  private final TurnstileVerifier turnstile;
  private final SessionService sessions;
  private final LoginEvents events;
  private final RateLimiter limiter;
  private final TransactionTemplate tx;
  private final EmailLinkService links;
  private final Clock clock;
  private final String dummyHash;

  PasswordAuthService(
      UserAccounts accounts,
      IdentityRepository identities,
      PasswordEncoder encoder,
      BreachedPasswordChecker breached,
      TurnstileVerifier turnstile,
      SessionService sessions,
      LoginEvents events,
      RateLimiter limiter,
      TransactionTemplate tx,
      EmailLinkService links,
      Clock clock) {
    this.accounts = accounts;
    this.identities = identities;
    this.encoder = encoder;
    this.breached = breached;
    this.turnstile = turnstile;
    this.sessions = sessions;
    this.events = events;
    this.limiter = limiter;
    this.tx = tx;
    this.links = links;
    this.clock = clock;
    // Burns the same Argon2 time for unknown emails, so response timing does not reveal accounts.
    this.dummyHash = encoder.encode(UUID.randomUUID().toString());
  }

  public AuthDtos.Session signUp(AuthDtos.PasswordSignUp req, ClientInfo info) {
    limiter.consume(info.ip(), AuthRateLimits.SIGN_UP);
    turnstile.verify(req.turnstileToken(), info.ip());
    PasswordPolicy.requireStrong(req.password());
    if (breached.isBreached(req.password())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.PASSWORD_BREACHED, "Password is too common");
    }
    SignUpPolicy.requireAge(req.birthDate(), LocalDate.now(clock));
    SignUpPolicy.requireConsents(req.consents());
    String email = UserAccounts.normalizeEmail(req.email());
    Optional<UserAccount> existing = accounts.findByEmail(email);
    if (existing.isPresent()) {
      throw takenBy(existing.get().id());
    }
    String hash = encoder.encode(req.password());
    UserAccount user;
    try {
      user =
          tx.execute(
              status -> {
                UserAccount created =
                    accounts.createCustomer(email, null, req.name(), info.locale());
                identities.insertPassword(created.id(), hash);
                identities.insertConsents(created.id(), req.consents(), clock.instant());
                return created;
              });
    } catch (DuplicateKeyException e) {
      throw emailTaken();
    }
    sendVerificationSafely(user.id(), email);
    return sessions.start(user, LoginEvents.Method.PASSWORD, info);
  }

  /**
   * The account already exists, so a mail failure must not fail sign-up. The inbox screen offers a
   * resend; the failure is logged without the address.
   */
  private void sendVerificationSafely(long userId, String email) {
    try {
      links.sendVerification(userId, email);
    } catch (RuntimeException e) {
      LOG.warn("auth.verify_mail.failed userId={} cause={}", userId, e.getClass().getSimpleName());
    }
  }

  public AuthDtos.Session signIn(AuthDtos.PasswordSignIn req, ClientInfo info) {
    limiter.consume(info.ip(), AuthRateLimits.SIGN_IN);
    turnstile.verify(req.turnstileToken(), info.ip());
    Optional<UserAccount> user = accounts.findByEmail(req.email());
    Long userId = user.map(UserAccount::id).orElse(null);
    Optional<IdentityRepository.PasswordIdentity> identity =
        user.flatMap(u -> identities.findPassword(u.id()));
    if (identity.isEmpty()) {
      encoder.matches(req.password(), dummyHash);
      throw failure(userId, info);
    }
    return verifyPassword(user.get(), identity.get(), req.password(), info);
  }

  private AuthDtos.Session verifyPassword(
      UserAccount user,
      IdentityRepository.PasswordIdentity identity,
      String password,
      ClientInfo info) {
    Instant now = clock.instant();
    if (identity.lockedUntil() != null && identity.lockedUntil().isAfter(now)) {
      events.record(user.id(), LoginEvents.Method.PASSWORD, LoginEvents.Outcome.LOCKED, info);
      throw new ApiException(
          HttpStatus.TOO_MANY_REQUESTS, ErrorCode.ACCOUNT_LOCKED, "Account temporarily locked");
    }
    if (!encoder.matches(password, identity.secretHash())) {
      registerFailure(identity, now);
      throw failure(user.id(), info);
    }
    if (user.status() != UserStatus.ACTIVE) {
      throw failure(user.id(), info);
    }
    identities.setFailures(identity.id(), 0, null);
    return sessions.start(user, LoginEvents.Method.PASSWORD, info);
  }

  private void registerFailure(IdentityRepository.PasswordIdentity identity, Instant now) {
    // An expired lock starts a fresh count rather than re-locking on the next wrong guess.
    int base = identity.lockedUntil() != null ? 0 : identity.failedAttempts();
    int count = base + 1;
    Instant until = count >= MAX_FAILURES ? now.plus(LOCK_FOR) : null;
    identities.setFailures(identity.id(), count, until);
  }

  private ApiException failure(Long userId, ClientInfo info) {
    events.record(userId, LoginEvents.Method.PASSWORD, LoginEvents.Outcome.FAILURE, info);
    return new ApiException(
        HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid credentials");
  }

  /** Tells the client which login the existing account uses, so it can offer only that one. */
  private ApiException takenBy(long userId) {
    if (identities.findPassword(userId).isPresent()) {
      return emailTaken();
    }
    if (identities.hasSocialLink(userId, "KAKAO")) {
      return new ApiException(
          HttpStatus.CONFLICT, ErrorCode.EMAIL_TAKEN_KAKAO, "Email registered with Kakao");
    }
    return new ApiException(
        HttpStatus.CONFLICT, ErrorCode.EMAIL_TAKEN_EMAIL_CODE, "Email registered with email code");
  }

  private static ApiException emailTaken() {
    return new ApiException(HttpStatus.CONFLICT, ErrorCode.EMAIL_TAKEN, "Email already registered");
  }
}
