package com.kovil.auth.internal;

import com.kovil.auth.api.AuthLinkSender;
import com.kovil.auth.api.EmailLinkPurpose;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Single-use links sent by email: verify the address after sign-up and reset a forgotten password.
 * Tokens are 256-bit random values; only their SHA-256 is stored, so a leaked table is not a
 * working link.
 */
@Service
public class EmailLinkService {

  private static final int TOKEN_BYTES = 32;

  private final UserAccounts accounts;
  private final IdentityRepository identities;
  private final EmailLinkRepository links;
  private final PasswordEncoder encoder;
  private final BreachedPasswordChecker breached;
  private final AuthLinkSender sender;
  private final RefreshTokenService refreshTokens;
  private final RateLimiter limiter;
  private final Clock clock;
  private final String linkBase;
  private final SecureRandom random = new SecureRandom();

  EmailLinkService(
      UserAccounts accounts,
      IdentityRepository identities,
      EmailLinkRepository links,
      PasswordEncoder encoder,
      BreachedPasswordChecker breached,
      AuthLinkSender sender,
      RefreshTokenService refreshTokens,
      RateLimiter limiter,
      Clock clock,
      @Value("${kovil.auth.email-link-base:https://app.kovilstyle.com}") String linkBase) {
    this.accounts = accounts;
    this.identities = identities;
    this.links = links;
    this.encoder = encoder;
    this.breached = breached;
    this.sender = sender;
    this.refreshTokens = refreshTokens;
    this.limiter = limiter;
    this.clock = clock;
    this.linkBase = linkBase;
  }

  /** Sent right after sign-up. The caller decides what to do if delivery fails. */
  public void sendVerification(long userId, String email) {
    send(EmailLinkPurpose.VERIFY_EMAIL, userId, email);
  }

  /** Resend from the "check your inbox" screen. A no-op once the address is verified. */
  public void resendVerification(UUID publicId) {
    UserAccount user = accounts.require(publicId);
    limiter.consume(String.valueOf(user.id()), AuthRateLimits.EMAIL_LINK_RESEND);
    if (links.verified(user.id())) {
      return;
    }
    String email =
        accounts
            .ownEmail(user.id())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "No email on account"));
    send(EmailLinkPurpose.VERIFY_EMAIL, user.id(), email);
  }

  public void verifyEmail(String raw) {
    redeem(EmailLinkPurpose.VERIFY_EMAIL, raw);
  }

  /** Always succeeds for the caller so that the response does not reveal which emails exist. */
  public void requestPasswordReset(String email, ClientInfo info) {
    limiter.consume(info.ip(), AuthRateLimits.PASSWORD_RESET);
    String normalized = UserAccounts.normalizeEmail(email);
    accounts
        .findByEmail(normalized)
        .filter(user -> identities.findPassword(user.id()).isPresent())
        .ifPresent(user -> send(EmailLinkPurpose.RESET_PASSWORD, user.id(), normalized));
  }

  /** Checks the password before consuming the link, so a weak choice keeps the link usable. */
  public void resetPassword(String raw, String password) {
    PasswordPolicy.requireStrong(password);
    if (breached.isBreached(password)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.PASSWORD_BREACHED, "Password is too common");
    }
    long userId = redeem(EmailLinkPurpose.RESET_PASSWORD, raw);
    IdentityRepository.PasswordIdentity identity =
        identities.findPassword(userId).orElseThrow(EmailLinkService::invalidLink);
    identities.replacePassword(identity.id(), encoder.encode(password));
    refreshTokens.revokeAllForUser(userId);
  }

  private void send(EmailLinkPurpose purpose, long userId, String email) {
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    Instant now = clock.instant();
    links.insert(userId, purpose, RefreshTokenService.hash(raw), now.plus(purpose.ttl()));
    sender.send(purpose, email, linkBase + purpose.path() + "?token=" + raw);
  }

  private long redeem(EmailLinkPurpose purpose, String raw) {
    return links
        .consume(purpose, RefreshTokenService.hash(raw), clock.instant())
        .orElseThrow(EmailLinkService::invalidLink);
  }

  private static ApiException invalidLink() {
    return new ApiException(
        HttpStatus.BAD_REQUEST, ErrorCode.EMAIL_LINK_INVALID, "Link is invalid or expired");
  }
}
