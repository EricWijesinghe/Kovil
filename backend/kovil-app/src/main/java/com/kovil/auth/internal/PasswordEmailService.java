package com.kovil.auth.internal;

import static com.kovil.auth.internal.AuthLinkPurpose.EMAIL_VERIFY;
import static com.kovil.auth.internal.AuthLinkPurpose.PASSWORD_RESET;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Email verification at sign-up (C-09) and password reset by link (C-11). Requests that name an
 * unknown or ineligible address return normally, so responses never reveal accounts.
 */
@Service
public class PasswordEmailService {

  static final Duration VERIFY_TTL = Duration.ofHours(24);
  static final Duration RESET_TTL = Duration.ofMinutes(30);

  /** Resend cooldown; matches the 60-second countdown on the inbox screen. */
  static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

  private static final int TOKEN_BYTES = 32;
  private static final String VERIFY_PATH = "/verify-email";
  private static final String RESET_PATH = "/reset-password";

  private final SecureRandom random = new SecureRandom();
  private final UserAccounts accounts;
  private final IdentityRepository identities;
  private final EmailTokenRepository tokens;
  private final PasswordEncoder encoder;
  private final BreachedPasswordChecker breached;
  private final TurnstileVerifier turnstile;
  private final AuthLinkMailer mailer;
  private final RateLimiter limiter;
  private final Clock clock;
  private final String linkBaseUrl;

  PasswordEmailService(
      UserAccounts accounts,
      IdentityRepository identities,
      EmailTokenRepository tokens,
      PasswordEncoder encoder,
      BreachedPasswordChecker breached,
      TurnstileVerifier turnstile,
      AuthLinkMailer mailer,
      RateLimiter limiter,
      Clock clock,
      @Value("${kovil.auth.link-base-url:http://localhost:3000}") String linkBaseUrl) {
    this.accounts = accounts;
    this.identities = identities;
    this.tokens = tokens;
    this.encoder = encoder;
    this.breached = breached;
    this.turnstile = turnstile;
    this.mailer = mailer;
    this.limiter = limiter;
    this.clock = clock;
    this.linkBaseUrl = linkBaseUrl;
  }

  /** Called right after a password sign-up creates the account. */
  void issueVerification(long userId, String email) {
    issue(userId, EMAIL_VERIFY, VERIFY_TTL, email);
  }

  /**
   * Resend from the inbox screen. Silent when the address is unknown, verified, or cooling down.
   */
  public void resendVerification(String email, String turnstileToken, ClientInfo info) {
    limiter.consume(info.ip(), AuthRateLimits.EMAIL_LINK_IP);
    turnstile.verify(turnstileToken, info.ip());
    String normalized = UserAccounts.normalizeEmail(email);
    accounts.findByEmail(normalized).ifPresent(user -> resendIfDue(user, normalized));
  }

  public void verifyEmail(String token) {
    EmailTokenRepository.Live live = consumeLive(EMAIL_VERIFY, token);
    identities.markEmailVerified(live.userId(), clock.instant());
  }

  /** Sends a reset link to accounts that have a password. Other addresses get no mail. */
  public void requestReset(String email, String turnstileToken, ClientInfo info) {
    limiter.consume(info.ip(), AuthRateLimits.EMAIL_LINK_IP);
    turnstile.verify(turnstileToken, info.ip());
    String normalized = UserAccounts.normalizeEmail(email);
    accounts
        .findByEmail(normalized)
        .filter(user -> identities.findPassword(user.id()).isPresent())
        .ifPresent(user -> issue(user.id(), PASSWORD_RESET, RESET_TTL, normalized));
  }

  public void confirmReset(String token, String password) {
    if (breached.isBreached(password)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.PASSWORD_BREACHED, "Password is too common");
    }
    EmailTokenRepository.Live live = consumeLive(PASSWORD_RESET, token);
    identities.replacePassword(live.userId(), encoder.encode(password));
  }

  private void resendIfDue(UserAccount user, String email) {
    if (identities.emailVerified(user.id())) {
      return;
    }
    Instant now = clock.instant();
    boolean cooling =
        tokens
            .lastIssuedAt(user.id(), EMAIL_VERIFY.name())
            .filter(last -> last.plus(RESEND_COOLDOWN).isAfter(now))
            .isPresent();
    if (!cooling) {
      issue(user.id(), EMAIL_VERIFY, VERIFY_TTL, email);
    }
  }

  private void issue(long userId, AuthLinkPurpose purpose, Duration ttl, String email) {
    Instant now = clock.instant();
    String raw = newToken();
    tokens.invalidateActive(userId, purpose.name(), now);
    tokens.insert(userId, purpose.name(), digest(raw), now.plus(ttl), now);
    String path = purpose == EMAIL_VERIFY ? VERIFY_PATH : RESET_PATH;
    mailer.send(purpose, email, linkBaseUrl + path + "?token=" + raw);
  }

  /** Any failure to consume (unknown, expired, used) gives the same answer. */
  private EmailTokenRepository.Live consumeLive(AuthLinkPurpose purpose, String token) {
    Instant now = clock.instant();
    Optional<EmailTokenRepository.Live> live = tokens.findLive(purpose.name(), digest(token), now);
    if (live.isEmpty() || !tokens.consume(live.get().id(), now)) {
      throw linkInvalid();
    }
    return live.get();
  }

  private String newToken() {
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  static String digest(String raw) {
    try {
      byte[] hash =
          MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }

  static ApiException linkInvalid() {
    return new ApiException(
        HttpStatus.BAD_REQUEST, ErrorCode.LINK_INVALID, "Link is invalid or expired");
  }
}
