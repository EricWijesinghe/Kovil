package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** ADR-063: email-code verify with the setup code, real bootstrap gates over mocked stores. */
class OtpLoginServiceBootstrapTest {

  private static final String EMAIL = "owner@example.com";
  private static final String TOKEN = "owner-bootstrap-token-for-tests";
  private static final AuthDtos.OtpVerify VERIFY = new AuthDtos.OtpVerify(EMAIL, null, "123456");

  private final UserAccounts accounts = mock(UserAccounts.class);
  private final IdentityRepository identities = mock(IdentityRepository.class);
  private final PasskeyRepository passkeys = mock(PasskeyRepository.class);
  private final SessionService sessions = mock(SessionService.class);
  private final AuthDtos.Session enrollment = new AuthDtos.Session("enroll", null, null);
  private final AuthDtos.Session normal = new AuthDtos.Session("access", "refresh", null);
  private final UserAccount owner =
      new UserAccount(
          7L, UUID.randomUUID(), "Owner", "en", UserStatus.ACTIVE, Set.of(Role.CUSTOMER));
  private OtpLoginService service;

  @BeforeEach
  void setUp() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
    when(sessions.startEnrollment(owner, TestFixtures.INFO)).thenReturn(enrollment);
    when(sessions.start(owner, LoginEvents.Method.EMAIL_OTP, TestFixtures.INFO)).thenReturn(normal);
    DeveloperBootstrap bootstrap =
        new DeveloperBootstrap(
            new DeveloperBootstrapProperties(EMAIL, "Owner", TOKEN),
            accounts,
            identities,
            passkeys,
            mock(AuditWriter.class));
    service =
        new OtpLoginService(
            mock(OtpService.class),
            accounts,
            sessions,
            (token, ip) -> {},
            bootstrap,
            new StaffEnrollment(identities, passkeys, mock(AuditWriter.class), (key, rule) -> {}));
  }

  @Test
  void ownerWithoutMfaAndRightTokenGetsEnrollmentSession() {
    AuthDtos.Session session = service.verify(VERIFY, TestFixtures.INFO, TOKEN);

    assertThat(session).isSameAs(enrollment);
    assertThat(session.refreshToken()).isNull();
    verify(sessions, never()).start(any(), any(), any());
  }

  @Test
  void consoleStaffIntentKeepsTheBootstrapEnrollmentForTheOwner() {
    AuthDtos.OtpVerify staffIntent = new AuthDtos.OtpVerify(EMAIL, null, "123456", true);

    assertThat(service.verify(staffIntent, TestFixtures.INFO, TOKEN)).isSameAs(enrollment);
    verify(sessions, never()).start(any(), any(), any());
  }

  @Test
  void consoleStaffIntentWithAWrongTokenNeverFallsBackToACustomerSession() {
    AuthDtos.OtpVerify staffIntent = new AuthDtos.OtpVerify(EMAIL, null, "123456", true);

    assertThatThrownBy(() -> service.verify(staffIntent, TestFixtures.INFO, "guess"))
        .isInstanceOf(ApiException.class);
    verify(sessions, never()).start(any(), any(), any());
    verify(sessions, never()).startEnrollment(any(), any());
  }

  @Test
  void wrongTokenFallsBackToThePlainCustomerSession() {
    AuthDtos.Session session = service.verify(VERIFY, TestFixtures.INFO, "guess");

    assertThat(session).isSameAs(normal);
    verify(sessions, never()).startEnrollment(any(), any());
  }

  @Test
  void noTokenFallsBackToThePlainCustomerSession() {
    assertThat(service.verify(VERIFY, TestFixtures.INFO, null)).isSameAs(normal);
    verify(sessions, never()).startEnrollment(any(), any());
  }

  @Test
  void otherEmailNeverGetsAnEnrollmentSession() {
    UserAccount other =
        new UserAccount(
            8L, UUID.randomUUID(), "Other", "en", UserStatus.ACTIVE, Set.of(Role.CUSTOMER));
    when(accounts.findByEmail("other@example.com")).thenReturn(Optional.of(other));

    service.verify(
        new AuthDtos.OtpVerify("other@example.com", null, "123456"), TestFixtures.INFO, TOKEN);

    verify(sessions, never()).startEnrollment(any(), any());
  }

  @Test
  void existingDeveloperRefusesEnrollment() {
    when(accounts.anyHolds(Role.DEVELOPER)).thenReturn(true);

    assertThat(service.verify(VERIFY, TestFixtures.INFO, TOKEN)).isSameAs(normal);
    verify(sessions, never()).startEnrollment(any(), any());
  }

  @Test
  void afterTotpEnrollmentTheSameTokenGrantsAndRefusesTheSession() {
    when(identities.hasTotp(7L)).thenReturn(true);
    when(accounts.grantRoleIfAbsent(7L, Role.DEVELOPER)).thenReturn(true);

    assertThatThrownBy(() -> service.verify(VERIFY, TestFixtures.INFO, TOKEN))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("DEVELOPER granted");
    verify(sessions, never()).startEnrollment(any(), any());
  }
}
