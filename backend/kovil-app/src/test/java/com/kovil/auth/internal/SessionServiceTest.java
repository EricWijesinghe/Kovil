package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SessionServiceTest {

  private final TokenService tokens = mock(TokenService.class);
  private final RefreshTokenService refreshTokens = mock(RefreshTokenService.class);
  private final LoginEvents events = mock(LoginEvents.class);
  private final UserAccounts accounts = mock(UserAccounts.class);
  private final RateLimiter limiter = (key, rule) -> {};
  private final SessionService sessions =
      new SessionService(tokens, refreshTokens, events, accounts, limiter);

  @Test
  void enrollmentSessionHasNoRefreshToken() {
    UserAccount customer = account(Role.CUSTOMER);
    when(tokens.issueEnrollment(eq(customer.publicId()), any())).thenReturn("enroll-jwt");

    AuthDtos.Session session = sessions.startEnrollment(customer, TestFixtures.INFO);

    org.assertj.core.api.Assertions.assertThat(session.accessToken()).isEqualTo("enroll-jwt");
    org.assertj.core.api.Assertions.assertThat(session.refreshToken()).isNull();
    verify(refreshTokens, never()).issue(any(Long.class), any(), any(), any());
    verify(tokens, never()).issueAccess(any(), any(), any(), any());
  }

  @Test
  void staffAccountCannotSignInWithPassword() {
    UserAccount staff = account(Role.STAFF, Role.CUSTOMER);

    assertThatThrownBy(() -> sessions.start(staff, LoginEvents.Method.PASSWORD, TestFixtures.INFO))
        .isInstanceOf(ApiException.class)
        .satisfies(
            e ->
                org.assertj.core.api.Assertions.assertThat(((ApiException) e).code())
                    .isEqualTo(ErrorCode.INVALID_CREDENTIALS));
  }

  @Test
  void staffAccountCannotSignInWithOtp() {
    UserAccount staff = account(Role.ADMIN);

    assertThatThrownBy(() -> sessions.start(staff, LoginEvents.Method.EMAIL_OTP, TestFixtures.INFO))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void staffTotpSessionUsesStaffAudience() {
    UserAccount staff = account(Role.DEVELOPER);

    sessions.start(staff, LoginEvents.Method.TOTP, TestFixtures.INFO);

    verify(tokens).issueAccess(eq(staff.publicId()), any(), any(), eq(Audience.STAFF));
  }

  @Test
  void customerSessionUsesCustomerAudience() {
    UserAccount customer = account(Role.CUSTOMER);

    sessions.start(customer, LoginEvents.Method.PASSWORD, TestFixtures.INFO);

    verify(tokens).issueAccess(eq(customer.publicId()), any(), any(), eq(Audience.CUSTOMER));
  }

  @Test
  void financeSessionFromMobileBrowserIsRejected() {
    UserAccount finance = account(Role.ADMIN, Role.FINANCE);
    ClientInfo mobile =
        new ClientInfo("203.0.113.7", null, "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0)", "en");

    assertThatThrownBy(() -> sessions.start(finance, LoginEvents.Method.TOTP, mobile))
        .isInstanceOf(ProblemException.class);
    verify(tokens, never()).issueAccess(any(), any(), any(), any());
  }

  @Test
  void financeSessionFromPcBrowserIsIssued() {
    UserAccount finance = account(Role.ADMIN, Role.FINANCE);
    ClientInfo pc =
        new ClientInfo("203.0.113.7", null, "Mozilla/5.0 (Windows NT 10.0; Win64)", "en");

    sessions.start(finance, LoginEvents.Method.TOTP, pc);

    verify(tokens).issueAccess(eq(finance.publicId()), any(), any(), eq(Audience.STAFF));
  }

  @Test
  void financeOnlyAccountIsAConsoleAudience() {
    UserAccount finance = account(Role.FINANCE, Role.CUSTOMER);

    sessions.start(finance, LoginEvents.Method.TOTP, TestFixtures.INFO);

    verify(tokens).issueAccess(eq(finance.publicId()), any(), any(), eq(Audience.STAFF));
  }

  @Test
  void financeOnlyAccountCannotSignInWithOtpOrPassword() {
    UserAccount finance = account(Role.FINANCE, Role.CUSTOMER);

    assertThatThrownBy(
            () -> sessions.start(finance, LoginEvents.Method.EMAIL_OTP, TestFixtures.INFO))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(
            () -> sessions.start(finance, LoginEvents.Method.PASSWORD, TestFixtures.INFO))
        .isInstanceOf(ApiException.class);
    verify(tokens, never()).issueAccess(any(), any(), any(), any());
  }

  @Test
  void consoleRolesAreStaffFinanceAdminDeveloper() {
    org.assertj.core.api.Assertions.assertThat(SessionService.isConsoleStaff(account(Role.FINANCE)))
        .isTrue();
    org.assertj.core.api.Assertions.assertThat(SessionService.isConsoleStaff(account(Role.STAFF)))
        .isTrue();
    org.assertj.core.api.Assertions.assertThat(
            SessionService.isConsoleStaff(account(Role.SELLER, Role.CUSTOMER)))
        .isFalse();
  }

  private static UserAccount account(Role... roles) {
    return new UserAccount(9L, UUID.randomUUID(), "Lee", "ko-KR", UserStatus.ACTIVE, Set.of(roles));
  }

  @Test
  void staffRefreshRejectsCustomerFamilyAndRevokesIt() {
    UUID family = UUID.randomUUID();
    when(refreshTokens.rotate(eq("raw"), any()))
        .thenReturn(new RefreshTokenService.Rotated(9L, family, Audience.CUSTOMER, "next"));

    assertThatThrownBy(() -> sessions.refreshStaff("raw", TestFixtures.INFO))
        .isInstanceOf(ApiException.class);

    verify(refreshTokens).revokeFamily(family);
    verify(tokens, never()).issueAccess(any(), any(), any(), any());
  }
}
