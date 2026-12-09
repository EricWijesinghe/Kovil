package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;

class DeveloperBootstrapTest {

  private static final String EMAIL = "EricWijesinghe@hotmail.com";
  private static final String NAME = "Eric Wijesinghe";
  private static final String TOKEN = "owner-bootstrap-token-for-tests";

  private UserAccounts accounts;
  private IdentityRepository identities;
  private PasskeyRepository passkeys;
  private AuditWriter audit;
  private UserAccount owner;

  @BeforeEach
  void setUp() {
    accounts = mock(UserAccounts.class);
    identities = mock(IdentityRepository.class);
    passkeys = mock(PasskeyRepository.class);
    audit = mock(AuditWriter.class);
    owner = account(7L, UserStatus.ACTIVE, Role.CUSTOMER);
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
    when(accounts.grantRoleIfAbsent(7L, Role.DEVELOPER)).thenReturn(true);
    when(identities.hasTotp(7L)).thenReturn(true);
  }

  @Test
  void grantsWhenEmailOtpTokenAndMfaAllMatch() {
    assertThat(bootstrap(TOKEN).grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isTrue();

    verify(accounts).updateName(owner.publicId(), NAME);
    verify(audit).append(any());
  }

  @Test
  void unverifiedSignInNeverGrants() {
    // Password, phone and passkey sign-ins prove no inbox, so they never grant, even with token and
    // MFA.
    for (LoginEvents.Method method :
        new LoginEvents.Method[] {
          LoginEvents.Method.PASSWORD, LoginEvents.Method.PHONE_OTP, LoginEvents.Method.PASSKEY
        }) {
      assertThat(bootstrap(TOKEN).grantIfEligible(owner, method, TOKEN))
          .as(method.name())
          .isFalse();
    }
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
    verify(audit, never()).append(any());
  }

  @Test
  void missingOrWrongTokenNeverGrants() {
    assertThat(bootstrap(TOKEN).grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, null))
        .isFalse();
    assertThat(bootstrap(TOKEN).grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, "guess"))
        .isFalse();
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
  }

  @Test
  void accountWithoutMfaNeverGrants() {
    when(identities.hasTotp(7L)).thenReturn(false);
    when(passkeys.hasAnyForUser(7L)).thenReturn(false);

    assertThat(bootstrap(TOKEN).grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isFalse();
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
  }

  @Test
  void passkeyCountsAsMfa() {
    when(identities.hasTotp(7L)).thenReturn(false);
    when(passkeys.hasAnyForUser(7L)).thenReturn(true);

    assertThat(bootstrap(TOKEN).grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isTrue();
  }

  @Test
  void otherAccountNeverGrants() {
    UserAccount other = account(8L, UserStatus.ACTIVE, Role.CUSTOMER);

    assertThat(bootstrap(TOKEN).grantIfEligible(other, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isFalse();
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
  }

  @Test
  void lockedAccountNeverGrants() {
    UserAccount locked = account(7L, UserStatus.LOCKED, Role.CUSTOMER);

    assertThat(bootstrap(TOKEN).grantIfEligible(locked, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isFalse();
  }

  @Test
  void noGrantWhenADeveloperAlreadyExists() {
    when(accounts.anyHolds(Role.DEVELOPER)).thenReturn(true);

    assertThat(bootstrap(TOKEN).grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isFalse();
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
  }

  @Test
  void idempotentWhenTheGrantAlreadyExists() {
    when(accounts.grantRoleIfAbsent(7L, Role.DEVELOPER)).thenReturn(false);

    assertThat(bootstrap(TOKEN).grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isFalse();
    verify(audit, never()).append(any());
  }

  @Test
  void disarmedWithoutTokenEvenWhenEverythingElseMatches() {
    assertThat(bootstrap(null).grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, null))
        .isFalse();
    assertThat(bootstrap("  ").grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, "  "))
        .isFalse();
    verify(accounts, never()).findByEmail(any());
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
  }

  @Test
  void enrollmentSessionWhenEveryGateHoldsButMfaIsMissing() {
    withoutMfa();

    assertThat(bootstrap(TOKEN).enrollmentEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isTrue();

    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo(DeveloperBootstrap.ENROLL_ACTION);
    assertThat(event.getValue().toString()).doesNotContain(TOKEN);
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
  }

  @Test
  void noEnrollmentSessionWithWrongOrMissingToken() {
    withoutMfa();
    DeveloperBootstrap bootstrap = bootstrap(TOKEN);

    assertThat(bootstrap.enrollmentEligible(owner, LoginEvents.Method.EMAIL_OTP, "guess"))
        .isFalse();
    assertThat(bootstrap.enrollmentEligible(owner, LoginEvents.Method.EMAIL_OTP, null)).isFalse();
    assertThat(bootstrap.enrollmentEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN + "x"))
        .isFalse();
    verify(audit, never()).append(any());
  }

  @Test
  void noEnrollmentSessionForAnotherEmail() {
    withoutMfa();
    UserAccount other = account(8L, UserStatus.ACTIVE, Role.CUSTOMER);

    assertThat(bootstrap(TOKEN).enrollmentEligible(other, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isFalse();
    verify(audit, never()).append(any());
  }

  @Test
  void noEnrollmentSessionWhenADeveloperAlreadyExists() {
    withoutMfa();
    when(accounts.anyHolds(Role.DEVELOPER)).thenReturn(true);

    assertThat(bootstrap(TOKEN).enrollmentEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isFalse();
    verify(audit, never()).append(any());
  }

  @Test
  void noEnrollmentSessionForLockedAccountOrNonEmailSignIn() {
    withoutMfa();
    UserAccount locked = account(7L, UserStatus.LOCKED, Role.CUSTOMER);
    DeveloperBootstrap bootstrap = bootstrap(TOKEN);

    assertThat(bootstrap.enrollmentEligible(locked, LoginEvents.Method.EMAIL_OTP, TOKEN)).isFalse();
    assertThat(bootstrap.enrollmentEligible(owner, LoginEvents.Method.PHONE_OTP, TOKEN)).isFalse();
    assertThat(bootstrap(null).enrollmentEligible(owner, LoginEvents.Method.EMAIL_OTP, null))
        .isFalse();
  }

  @Test
  void noEnrollmentSessionOnceMfaExists() {
    // TOTP is enrolled (setUp): the grant path runs instead.
    assertThat(bootstrap(TOKEN).enrollmentEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN))
        .isFalse();
  }

  @Test
  void tokenNeverReachesTheLog() {
    Logger logger = (Logger) LoggerFactory.getLogger(DeveloperBootstrap.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      DeveloperBootstrap bootstrap = bootstrap(TOKEN);
      bootstrap.grantIfEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN);
      withoutMfa();
      bootstrap.enrollmentEligible(owner, LoginEvents.Method.EMAIL_OTP, TOKEN);
      bootstrap.enrollmentEligible(owner, LoginEvents.Method.EMAIL_OTP, "wrong-" + TOKEN);
    } finally {
      logger.detachAppender(appender);
    }

    assertThat(appender.list).isNotEmpty();
    assertThat(appender.list)
        .allSatisfy(e -> assertThat(e.getFormattedMessage()).doesNotContain(TOKEN));
  }

  private void withoutMfa() {
    when(identities.hasTotp(7L)).thenReturn(false);
    when(passkeys.hasAnyForUser(7L)).thenReturn(false);
  }

  private DeveloperBootstrap bootstrap(String token) {
    return new DeveloperBootstrap(
        new DeveloperBootstrapProperties(EMAIL, NAME, token),
        accounts,
        identities,
        passkeys,
        audit);
  }

  private static UserAccount account(long id, UserStatus status, Role... roles) {
    return new UserAccount(
        id, UUID.nameUUIDFromBytes(("u" + id).getBytes()), "Eric", "en", status, Set.of(roles));
  }
}
