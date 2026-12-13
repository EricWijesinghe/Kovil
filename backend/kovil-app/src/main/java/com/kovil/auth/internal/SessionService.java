package com.kovil.auth.internal;

import com.kovil.security.FinanceGate;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserDtos;
import com.kovil.user.api.UserStatus;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Issues and renews sessions: an access JWT plus a refresh token in one family. */
@Service
public class SessionService {

  private static final Set<LoginEvents.Method> STAFF_METHODS =
      EnumSet.of(LoginEvents.Method.TOTP, LoginEvents.Method.PASSKEY);

  private static final Set<Role> CONSOLE_ROLES =
      EnumSet.of(Role.STAFF, Role.FINANCE, Role.ADMIN, Role.DEVELOPER);

  private final TokenService tokens;
  private final RefreshTokenService refreshTokens;
  private final LoginEvents events;
  private final UserAccounts accounts;
  private final RateLimiter limiter;

  SessionService(
      TokenService tokens,
      RefreshTokenService refreshTokens,
      LoginEvents events,
      UserAccounts accounts,
      RateLimiter limiter) {
    this.tokens = tokens;
    this.refreshTokens = refreshTokens;
    this.events = events;
    this.accounts = accounts;
    this.limiter = limiter;
  }

  AuthDtos.Session start(UserAccount user, LoginEvents.Method method, ClientInfo info) {
    if (user.roles().contains(Role.FINANCE) && FinanceGate.isMobile(info.userAgent())) {
      // ADR-056: finance is PC-only, so a mobile browser never receives a session.
      throw new ProblemException(
          HttpStatus.FORBIDDEN, FinanceGate.PC_ONLY_CODE, "finance is PC-only");
    }
    Audience audience = audienceOf(user);
    if (audience == Audience.STAFF && !STAFF_METHODS.contains(method)) {
      // Staff must pass TOTP or a passkey; password and OTP sign-in cannot mint a staff session.
      throw new ApiException(
          HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid credentials");
    }
    UUID family = Ids.newUuidV7();
    AuthDtos.Session session = build(user, family, audience, info);
    events.record(user.id(), method, LoginEvents.Outcome.SUCCESS, info);
    return session;
  }

  /**
   * ADR-063 bootstrap: a short access token scoped to TOTP enrollment and logout. No refresh token
   * is issued, so it cannot be renewed; the sid names no family.
   */
  AuthDtos.Session startEnrollment(UserAccount user, ClientInfo info) {
    String access = tokens.issueEnrollment(user.publicId(), Ids.newUuidV7());
    events.record(user.id(), LoginEvents.Method.EMAIL_OTP, LoginEvents.Outcome.SUCCESS, info);
    return new AuthDtos.Session(access, null, UserDtos.toMe(user, null));
  }

  public AuthDtos.Session refresh(String raw, ClientInfo info) {
    return rotate(raw, info, null);
  }

  /**
   * Console refresh: only STAFF-audience families may renew here, so a customer token cannot mint
   * one.
   */
  public AuthDtos.Session refreshStaff(String raw, ClientInfo info) {
    return rotate(raw, info, Audience.STAFF);
  }

  private AuthDtos.Session rotate(String raw, ClientInfo info, Audience required) {
    limiter.consume(info.ip(), AuthRateLimits.REFRESH);
    RefreshTokenService.Rotated rotated = refreshTokens.rotate(raw, info);
    if (required != null && rotated.audience() != required) {
      refreshTokens.revokeFamily(rotated.family());
      throw invalid();
    }
    UserAccount user = accounts.findById(rotated.userId()).orElseThrow(() -> invalid());
    if (user.status() != UserStatus.ACTIVE) {
      refreshTokens.revokeFamily(rotated.family());
      throw invalid();
    }
    String access =
        tokens.issueAccess(user.publicId(), roles(user), rotated.family(), rotated.audience());
    events.record(user.id(), LoginEvents.Method.REFRESH, LoginEvents.Outcome.SUCCESS, info);
    return new AuthDtos.Session(access, rotated.nextToken(), UserDtos.toMe(user, null));
  }

  public void logout(UUID sessionId) {
    refreshTokens.revokeFamily(sessionId);
  }

  static Audience audienceOf(UserAccount user) {
    return isConsoleStaff(user) ? Audience.STAFF : Audience.CUSTOMER;
  }

  /**
   * Console roles (STAFF, FINANCE, ADMIN, DEVELOPER): any of them makes the account staff, so it
   * signs in only with TOTP or a passkey.
   */
  static boolean isConsoleStaff(UserAccount user) {
    return user.roles().stream().anyMatch(CONSOLE_ROLES::contains);
  }

  private AuthDtos.Session build(
      UserAccount user, UUID family, Audience audience, ClientInfo info) {
    String access = tokens.issueAccess(user.publicId(), roles(user), family, audience);
    String refresh = refreshTokens.issue(user.id(), family, audience, info);
    return new AuthDtos.Session(access, refresh, UserDtos.toMe(user, null));
  }

  private static List<Role> roles(UserAccount user) {
    return user.roles().stream().sorted().toList();
  }

  private static ApiException invalid() {
    return new ApiException(
        HttpStatus.UNAUTHORIZED, ErrorCode.REFRESH_INVALID, "Invalid refresh token");
  }
}
