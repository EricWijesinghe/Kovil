package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.auth.api.OtpChannel;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * First-time staff MFA enrollment: a console role holder with no TOTP and no passkey proves the
 * inbox with an email code and gets the enrollment-only session; everyone else gets one generic
 * refusal.
 */
class OtpLoginServiceStaffEnrollmentTest {

  private static final String EMAIL = "staff@example.com";
  private static final AuthDtos.OtpVerify STAFF_VERIFY =
      new AuthDtos.OtpVerify(EMAIL, null, "123456", true);

  private final OtpService otp = mock(OtpService.class);
  private final UserAccounts accounts = mock(UserAccounts.class);
  private final IdentityRepository identities = mock(IdentityRepository.class);
  private final PasskeyRepository passkeys = mock(PasskeyRepository.class);
  private final SessionService sessions = mock(SessionService.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final RateLimiter limiter = mock(RateLimiter.class);
  private final AuthDtos.Session enrollment = new AuthDtos.Session("enroll", null, null);
  private OtpLoginService service;

  @BeforeEach
  void setUp() {
    when(sessions.startEnrollment(any(), eq(TestFixtures.INFO))).thenReturn(enrollment);
    DeveloperBootstrap bootstrap =
        new DeveloperBootstrap(
            new DeveloperBootstrapProperties(null, "Owner", null),
            accounts,
            identities,
            passkeys,
            audit);
    StaffEnrollment staffEnrollment = new StaffEnrollment(identities, passkeys, audit, limiter);
    service =
        new OtpLoginService(otp, accounts, sessions, (token, ip) -> {}, bootstrap, staffEnrollment);
  }

  @ParameterizedTest
  @EnumSource(
      value = Role.class,
      names = {"STAFF", "FINANCE", "ADMIN", "DEVELOPER"})
  void consoleRoleWithoutMfaGetsTheEnrollmentOnlySession(Role role) {
    UserAccount user = account(UserStatus.ACTIVE, role);
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(user));

    AuthDtos.Session session = service.verify(STAFF_VERIFY, TestFixtures.INFO, null);

    assertThat(session).isSameAs(enrollment);
    assertThat(session.refreshToken()).isNull();
    verify(otp).verify(OtpChannel.EMAIL, EMAIL, "123456");
    verify(sessions).startEnrollment(user, TestFixtures.INFO);
    verify(sessions, never()).start(any(), any(), any());
    verify(audit)
        .append(argThat(e -> StaffEnrollment.ACTION.equals(e.action()) && e.actorId() == 7L));
  }

  @Test
  void theStaffIntentConsumesThePerIpStaffBucket() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(account(UserStatus.ACTIVE)));

    service.verify(STAFF_VERIFY, TestFixtures.INFO, null);

    verify(limiter).consume(TestFixtures.INFO.ip(), AuthRateLimits.STAFF_ENROLL);
  }

  @Test
  void rateLimitedCallerNeverReachesTheCodeCheck() {
    doThrow(
            new ApiException(
                org.springframework.http.HttpStatus.TOO_MANY_REQUESTS,
                ErrorCode.RATE_LIMITED,
                "slow down"))
        .when(limiter)
        .consume(anyString(), eq(AuthRateLimits.STAFF_ENROLL));

    assertThatThrownBy(() -> service.verify(STAFF_VERIFY, TestFixtures.INFO, null))
        .isInstanceOf(ApiException.class);
    verify(otp, never()).verify(any(), any(), any());
  }

  @Test
  void wrongCodeNeverIssuesAnything() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(account(UserStatus.ACTIVE)));
    doThrow(
            new ApiException(
                org.springframework.http.HttpStatus.UNAUTHORIZED,
                ErrorCode.OTP_INVALID,
                "Invalid code"))
        .when(otp)
        .verify(OtpChannel.EMAIL, EMAIL, "123456");

    assertThatThrownBy(() -> service.verify(STAFF_VERIFY, TestFixtures.INFO, null))
        .isInstanceOf(ApiException.class);
    verify(sessions, never()).startEnrollment(any(), any());
  }

  @Test
  void staffWithTotpIsRefusedGenerically() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(account(UserStatus.ACTIVE)));
    when(identities.hasTotp(7L)).thenReturn(true);

    assertRefusedWithoutSession();
  }

  @Test
  void staffWithPasskeyIsRefusedGenerically() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(account(UserStatus.ACTIVE)));
    when(passkeys.hasAnyForUser(7L)).thenReturn(true);

    assertRefusedWithoutSession();
  }

  @Test
  void lockedStaffIsRefusedGenerically() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(account(UserStatus.LOCKED)));

    assertRefusedWithoutSession();
  }

  @Test
  void customerIsRefusedGenericallyAndGetsNoCustomerSession() {
    UserAccount customer =
        new UserAccount(
            7L, UUID.randomUUID(), "Kim", "ko", UserStatus.ACTIVE, Set.of(Role.CUSTOMER));
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(customer));

    assertRefusedWithoutSession();
  }

  @Test
  void sellerIsRefusedGenerically() {
    UserAccount seller =
        new UserAccount(
            7L,
            UUID.randomUUID(),
            "Lee",
            "ko",
            UserStatus.ACTIVE,
            Set.of(Role.CUSTOMER, Role.SELLER));
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(seller));

    assertRefusedWithoutSession();
  }

  @Test
  void unknownEmailIsRefusedGenericallyAndNoAccountIsCreated() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.empty());

    assertRefusedWithoutSession();
    verify(accounts, never()).createCustomer(any(), any(), any(), any());
  }

  @Test
  void aJunkBootstrapHeaderNeverLetsTheStaffIntentCreateAnAccount() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.verify(STAFF_VERIFY, TestFixtures.INFO, "junk"))
        .isInstanceOf(ApiException.class);
    verify(accounts, never()).createCustomer(any(), any(), any(), any());
    verify(sessions, never()).startEnrollment(any(), any());
  }

  @Test
  void withoutTheStaffIntentAStaffAccountNeverGetsAnEnrollmentSession() {
    UserAccount staff = account(UserStatus.ACTIVE);
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(staff));

    service.verify(new AuthDtos.OtpVerify(EMAIL, null, "123456"), TestFixtures.INFO, null);

    // The plain path hands staff to SessionService.start, which refuses OTP for staff audiences.
    verify(sessions).start(staff, LoginEvents.Method.EMAIL_OTP, TestFixtures.INFO);
    verify(sessions, never()).startEnrollment(any(), any());
    verify(limiter, never()).consume(anyString(), eq(AuthRateLimits.STAFF_ENROLL));
  }

  private void assertRefusedWithoutSession() {
    assertThatThrownBy(() -> service.verify(STAFF_VERIFY, TestFixtures.INFO, null))
        .isInstanceOf(ApiException.class)
        .satisfies(
            e -> {
              ApiException api = (ApiException) e;
              assertThat(api.code()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
              assertThat(api.getMessage()).isEqualTo("Invalid credentials");
            });
    verify(sessions, never()).startEnrollment(any(), any());
    verify(sessions, never()).start(any(), any(), any());
    verify(audit, never()).append(any());
  }

  private static UserAccount account(UserStatus status, Role... extra) {
    Role role = extra.length == 0 ? Role.STAFF : extra[0];
    return new UserAccount(
        7L, UUID.randomUUID(), "Park", "ko", status, Set.of(Role.CUSTOMER, role));
  }
}
