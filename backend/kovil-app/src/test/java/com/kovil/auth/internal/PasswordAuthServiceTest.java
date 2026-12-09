package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class PasswordAuthServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static final String EMAIL = "buyer@example.com";
  private static final String PASSWORD = "correct-horse-battery";
  private static final UserAccount USER =
      new UserAccount(
          1L, UUID.randomUUID(), "Kim", "ko-KR", UserStatus.ACTIVE, Set.of(Role.CUSTOMER));

  private final UserAccounts accounts = mock(UserAccounts.class);
  private final IdentityRepository identities = mock(IdentityRepository.class);
  private final SessionService sessions = mock(SessionService.class);
  private final LoginEvents events = mock(LoginEvents.class);
  private final PasswordEmailService emails = mock(PasswordEmailService.class);
  private final KakaoIdentityRepository kakao = mock(KakaoIdentityRepository.class);
  private final PasswordEncoder encoder = new PasswordConfig().passwordEncoder();
  private PasswordAuthService service;

  @BeforeEach
  void setUp() {
    Clock clock = new MutableClock(NOW);
    RateLimiter noLimit = (key, rule) -> {};
    TransactionTemplate tx = new TransactionTemplate(mock(PlatformTransactionManager.class));
    service =
        new PasswordAuthService(
            accounts,
            identities,
            encoder,
            new NoBreachCheck(),
            (token, ip) -> {},
            sessions,
            events,
            noLimit,
            tx,
            clock,
            emails,
            kakao);
  }

  @Test
  void argon2idHashUsesBacklogParameters() {
    String hash = encoder.encode(PASSWORD);

    assertThat(hash).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
  }

  @Test
  void wrongPasswordCountsTowardLockAtFifth() {
    IdentityRepository.PasswordIdentity identity =
        new IdentityRepository.PasswordIdentity(7L, encoder.encode(PASSWORD), 4, null);
    stubUser(identity);

    assertThatThrownBy(
            () ->
                service.signIn(
                    new AuthDtos.PasswordSignIn(EMAIL, "wrong-password-1", null),
                    TestFixtures.INFO))
        .isInstanceOf(ApiException.class)
        .extracting(e -> ((ApiException) e).code())
        .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    verify(identities).setFailures(7L, 5, NOW.plus(PasswordAuthService.LOCK_FOR));
  }

  @Test
  void lockedIdentityRejectsWithoutCheckingPassword() {
    IdentityRepository.PasswordIdentity identity =
        new IdentityRepository.PasswordIdentity(
            7L, encoder.encode(PASSWORD), 5, NOW.plusSeconds(60));
    stubUser(identity);

    assertThatThrownBy(
            () ->
                service.signIn(
                    new AuthDtos.PasswordSignIn(EMAIL, PASSWORD, null), TestFixtures.INFO))
        .isInstanceOf(ApiException.class)
        .extracting(e -> ((ApiException) e).code())
        .isEqualTo(ErrorCode.ACCOUNT_LOCKED);
    verify(identities, never()).setFailures(eq(7L), anyInt(), any());
  }

  @Test
  void correctPasswordResetsCounterAndStartsSession() {
    IdentityRepository.PasswordIdentity identity =
        new IdentityRepository.PasswordIdentity(7L, encoder.encode(PASSWORD), 2, null);
    stubUser(identity);
    AuthDtos.Session session = new AuthDtos.Session("a", "r", null);
    when(sessions.start(eq(USER), eq(LoginEvents.Method.PASSWORD), any())).thenReturn(session);

    AuthDtos.Session result =
        service.signIn(new AuthDtos.PasswordSignIn(EMAIL, PASSWORD, null), TestFixtures.INFO);

    assertThat(result).isEqualTo(session);
    verify(identities).setFailures(7L, 0, null);
  }

  @Test
  void unknownEmailLooksLikeWrongPassword() {
    when(accounts.findByEmail(anyString())).thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                service.signIn(
                    new AuthDtos.PasswordSignIn("nobody@example.com", PASSWORD, null),
                    TestFixtures.INFO))
        .isInstanceOf(ApiException.class)
        .extracting(e -> ((ApiException) e).code())
        .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
  }

  @Test
  void duplicateEmailOnSignUpIsConflict() {
    when(accounts.findByEmail(anyString())).thenReturn(Optional.of(USER));

    assertThatThrownBy(
            () -> service.signUp(signUpBody(LocalDate.of(1990, 1, 1), true), TestFixtures.INFO))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).code()).isEqualTo(ErrorCode.EMAIL_TAKEN));
  }

  @Test
  void under14IsBlockedBeforeCollisionCheck() {
    assertThatThrownBy(
            () ->
                service.signUp(
                    signUpBody(LocalDate.of(2026, 1, 1).minusYears(13), true), TestFixtures.INFO))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).code()).isEqualTo(ErrorCode.AGE_RESTRICTED));
  }

  @Test
  void missingRequiredConsentIsRejected() {
    assertThatThrownBy(
            () -> service.signUp(signUpBody(LocalDate.of(1990, 1, 1), false), TestFixtures.INFO))
        .isInstanceOf(ApiException.class)
        .satisfies(
            e -> assertThat(((ApiException) e).code()).isEqualTo(ErrorCode.CONSENT_REQUIRED));
  }

  private static AuthDtos.PasswordSignUp signUpBody(LocalDate birth, boolean terms) {
    AuthDtos.Consents consents =
        new AuthDtos.Consents(terms, true, false, SignUpPolicy.TERMS_VERSION);
    return new AuthDtos.PasswordSignUp(EMAIL, PASSWORD, "Kim", birth, consents, null);
  }

  private void stubUser(IdentityRepository.PasswordIdentity identity) {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(USER));
    when(identities.findPassword(USER.id())).thenReturn(Optional.of(identity));
    when(identities.emailVerified(USER.id())).thenReturn(true);
  }

  @Test
  void signUpCreatesUnverifiedAccountAndMailsLinkWithoutSession() {
    when(accounts.createCustomer(EMAIL, null, "Kim", "ko-KR")).thenReturn(USER);

    service.signUp(signUpBody(LocalDate.of(1990, 1, 1), true), TestFixtures.INFO);

    verify(emails).issueVerification(USER.id(), EMAIL);
    verify(sessions, never()).start(any(), any(), any());
  }

  @Test
  void signUpOnKakaoOnlyEmailReturnsKakaoCode() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(USER));
    when(identities.findPassword(USER.id())).thenReturn(Optional.empty());
    when(kakao.linked(USER.id())).thenReturn(true);

    assertThatThrownBy(
            () -> service.signUp(signUpBody(LocalDate.of(1990, 1, 1), true), TestFixtures.INFO))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.EMAIL_TAKEN_KAKAO));
  }

  @Test
  void signUpOnPasswordEmailReturnsGenericTakenCode() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(USER));
    when(identities.findPassword(USER.id()))
        .thenReturn(Optional.of(new IdentityRepository.PasswordIdentity(7L, "h", 0, null)));

    assertThatThrownBy(
            () -> service.signUp(signUpBody(LocalDate.of(1990, 1, 1), true), TestFixtures.INFO))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.EMAIL_TAKEN));
  }

  @Test
  void unverifiedEmailCannotSignInEvenWithCorrectPassword() {
    stubUser(new IdentityRepository.PasswordIdentity(7L, encoder.encode(PASSWORD), 0, null));
    when(identities.emailVerified(USER.id())).thenReturn(false);

    assertThatThrownBy(
            () ->
                service.signIn(
                    new AuthDtos.PasswordSignIn(EMAIL, PASSWORD, null), TestFixtures.INFO))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.EMAIL_NOT_VERIFIED));
    verify(sessions, never()).start(any(), any(), any());
  }
}
