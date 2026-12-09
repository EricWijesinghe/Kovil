package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PasswordEmailServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static final String EMAIL = "buyer@example.com";
  private static final UserAccount USER =
      new UserAccount(
          7L, UUID.randomUUID(), "Kim", "ko-KR", UserStatus.ACTIVE, Set.of(Role.CUSTOMER));

  private final UserAccounts accounts = mock(UserAccounts.class);
  private final IdentityRepository identities = mock(IdentityRepository.class);
  private final EmailTokenRepository tokens = mock(EmailTokenRepository.class);
  private final AuthLinkMailer mailer = mock(AuthLinkMailer.class);
  private PasswordEmailService service;

  @BeforeEach
  void setUp() {
    service =
        new PasswordEmailService(
            accounts,
            identities,
            tokens,
            new PasswordConfig().passwordEncoder(),
            password -> password.contains("breached"),
            (token, ip) -> {},
            mailer,
            (key, rule) -> {},
            new MutableClock(NOW),
            "https://kovil.test");
  }

  @Test
  void issuedLinkCarriesRawTokenButStoresOnlyItsDigest() {
    service.issueVerification(7L, EMAIL);

    String link = capturedLink(AuthLinkPurpose.EMAIL_VERIFY);
    String raw = link.substring(link.indexOf("token=") + "token=".length());
    assertThat(link).startsWith("https://kovil.test/verify-email?token=");
    verify(tokens)
        .insert(
            eq(7L),
            eq("EMAIL_VERIFY"),
            eq(PasswordEmailService.digest(raw)),
            eq(NOW.plus(PasswordEmailService.VERIFY_TTL)),
            eq(NOW));
    assertThat(PasswordEmailService.digest(raw)).isNotEqualTo(raw);
  }

  @Test
  void verifyEmailMarksAccountVerifiedOnce() {
    when(tokens.findLive(eq("EMAIL_VERIFY"), anyString(), eq(NOW)))
        .thenReturn(Optional.of(new EmailTokenRepository.Live(9L, 7L)));
    when(tokens.consume(9L, NOW)).thenReturn(true);

    service.verifyEmail("raw-token");

    verify(identities).markEmailVerified(7L, NOW);
  }

  @Test
  void replayedOrUnknownVerifyLinkIsRejectedWithoutVerifying() {
    when(tokens.findLive(eq("EMAIL_VERIFY"), anyString(), eq(NOW)))
        .thenReturn(Optional.of(new EmailTokenRepository.Live(9L, 7L)));
    when(tokens.consume(9L, NOW)).thenReturn(false);

    assertThatThrownBy(() -> service.verifyEmail("raw-token"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.LINK_INVALID));
    verify(identities, never()).markEmailVerified(anyLong(), any());
  }

  @Test
  void resetForUnknownEmailSendsNothing() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.empty());

    service.requestReset(EMAIL, null, TestFixtures.INFO);

    verify(mailer, never()).send(any(), any(), any());
  }

  @Test
  void resetForKakaoOnlyAccountSendsNothing() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(USER));
    when(identities.findPassword(7L)).thenReturn(Optional.empty());

    service.requestReset(EMAIL, null, TestFixtures.INFO);

    verify(mailer, never()).send(any(), any(), any());
  }

  @Test
  void resetForPasswordAccountMailsThirtyMinuteLink() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(USER));
    when(identities.findPassword(7L))
        .thenReturn(Optional.of(new IdentityRepository.PasswordIdentity(1L, "h", 0, null)));

    service.requestReset(EMAIL, null, TestFixtures.INFO);

    verify(tokens)
        .insert(eq(7L), eq("PASSWORD_RESET"), anyString(), eq(NOW.plusSeconds(1800)), eq(NOW));
    assertThat(capturedLink(AuthLinkPurpose.PASSWORD_RESET)).contains("/reset-password?token=");
  }

  @Test
  void resendInsideCooldownDoesNotMail() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(USER));
    when(identities.emailVerified(7L)).thenReturn(false);
    when(tokens.lastIssuedAt(7L, "EMAIL_VERIFY")).thenReturn(Optional.of(NOW.minusSeconds(10)));

    service.resendVerification(EMAIL, null, TestFixtures.INFO);

    verify(mailer, never()).send(any(), any(), any());
  }

  @Test
  void breachedPasswordIsRejectedBeforeTokenIsSpent() {
    assertThatThrownBy(() -> service.confirmReset("raw", "breached-password-1"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.PASSWORD_BREACHED));
    verify(tokens, never()).findLive(any(), any(), any());
  }

  private String capturedLink(AuthLinkPurpose purpose) {
    ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
    verify(mailer).send(eq(purpose), eq(EMAIL), link.capture());
    return link.getValue();
  }
}
