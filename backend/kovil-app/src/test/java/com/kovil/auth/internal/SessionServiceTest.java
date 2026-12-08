package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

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
      new SessionService(
          tokens,
          refreshTokens,
          events,
          accounts,
          limiter,
          new DeveloperBootstrap(
              new DeveloperBootstrapProperties(null, null),
              accounts,
              mock(com.kovil.audit.AuditWriter.class)));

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

  private static UserAccount account(Role... roles) {
    return new UserAccount(9L, UUID.randomUUID(), "Lee", "ko-KR", UserStatus.ACTIVE, Set.of(roles));
  }
}
