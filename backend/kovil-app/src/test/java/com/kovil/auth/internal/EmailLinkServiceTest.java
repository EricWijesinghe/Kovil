package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.auth.api.AuthLinkSender;
import com.kovil.auth.api.EmailLinkPurpose;
import com.kovil.shared.ratelimit.RateLimiter;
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
import org.springframework.security.crypto.password.PasswordEncoder;

class EmailLinkServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static final String EMAIL = "buyer@example.com";
  private static final String PASSWORD = "correct-horse-battery";
  private static final String BASE = "https://app.example.test";
  private static final UserAccount USER =
      new UserAccount(
          1L, UUID.randomUUID(), "Kim", "ko-KR", UserStatus.ACTIVE, Set.of(Role.CUSTOMER));

  private final UserAccounts accounts = mock(UserAccounts.class);
  private final IdentityRepository identities = mock(IdentityRepository.class);
  private final EmailLinkRepository links = mock(EmailLinkRepository.class);
  private final PasswordEncoder encoder = new PasswordConfig().passwordEncoder();
  private final BreachedPasswordChecker breached = mock(BreachedPasswordChecker.class);
  private final AuthLinkSender sender = mock(AuthLinkSender.class);
  private final RefreshTokenService refreshTokens = mock(RefreshTokenService.class);
  private EmailLinkService service;

  @BeforeEach
  void setUp() {
    RateLimiter noLimit = (key, rule) -> {};
    service =
        new EmailLinkService(
            accounts,
            identities,
            links,
            encoder,
            breached,
            sender,
            refreshTokens,
            noLimit,
            new MutableClock(NOW),
            BASE);
  }

  @Test
  void verificationStoresOnlyHashAndMailsLinkWithToken() {
    service.sendVerification(USER.id(), EMAIL);

    ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
    ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
    verify(links)
        .insert(eq(USER.id()), eq(EmailLinkPurpose.VERIFY_EMAIL), hash.capture(), eq(expiry(24)));
    verify(sender).send(eq(EmailLinkPurpose.VERIFY_EMAIL), eq(EMAIL), url.capture());
    String token = url.getValue().substring(url.getValue().indexOf("token=") + 6);
    assertThat(url.getValue()).startsWith(BASE + "/verify-email?token=");
    assertThat(hash.getValue()).isEqualTo(RefreshTokenService.hash(token)).isNotEqualTo(token);
  }

  @Test
  void resendIsNoOpOnceVerified() {
    when(accounts.require(USER.publicId())).thenReturn(USER);
    when(links.verified(USER.id())).thenReturn(true);

    service.resendVerification(USER.publicId());

    verify(sender, never()).send(any(), anyString(), anyString());
  }

  @Test
  void resendMailsUnverifiedAccount() {
    when(accounts.require(USER.publicId())).thenReturn(USER);
    when(accounts.ownEmail(USER.id())).thenReturn(Optional.of(EMAIL));

    service.resendVerification(USER.publicId());

    verify(sender).send(eq(EmailLinkPurpose.VERIFY_EMAIL), eq(EMAIL), anyString());
  }

  @Test
  void unknownVerificationTokenIsRejected() {
    when(links.consume(eq(EmailLinkPurpose.VERIFY_EMAIL), anyString(), any()))
        .thenReturn(Optional.empty());

    assertThatCode(() -> service.verifyEmail("not-a-token"), ErrorCode.EMAIL_LINK_INVALID);
  }

  @Test
  void resetForUnknownEmailSendsNothing() {
    when(accounts.findByEmail(anyString())).thenReturn(Optional.empty());

    service.requestPasswordReset(EMAIL, TestFixtures.INFO);

    verify(sender, never()).send(any(), anyString(), anyString());
  }

  @Test
  void resetForSocialOnlyAccountSendsNothing() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(USER));
    when(identities.findPassword(USER.id())).thenReturn(Optional.empty());

    service.requestPasswordReset(EMAIL, TestFixtures.INFO);

    verify(sender, never()).send(any(), anyString(), anyString());
  }

  @Test
  void resetForPasswordAccountMailsLink() {
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(USER));
    when(identities.findPassword(USER.id()))
        .thenReturn(
            Optional.of(
                new IdentityRepository.PasswordIdentity(7L, encoder.encode(PASSWORD), 0, null)));

    service.requestPasswordReset(EMAIL, TestFixtures.INFO);

    verify(links).insert(eq(USER.id()), eq(EmailLinkPurpose.RESET_PASSWORD), anyString(), any());
    verify(sender).send(eq(EmailLinkPurpose.RESET_PASSWORD), eq(EMAIL), anyString());
  }

  @Test
  void breachedNewPasswordDoesNotConsumeLink() {
    when(breached.isBreached("password1234")).thenReturn(true);

    assertThatThrownBy(() -> service.resetPassword("token", "password1234"))
        .isInstanceOf(ApiException.class)
        .extracting(e -> ((ApiException) e).code())
        .isEqualTo(ErrorCode.PASSWORD_BREACHED);
    verify(links, never()).consume(any(), anyString(), any());
  }

  @Test
  void validResetReplacesPasswordAndRevokesSessions() {
    when(links.consume(eq(EmailLinkPurpose.RESET_PASSWORD), anyString(), any()))
        .thenReturn(Optional.of(USER.id()));
    when(identities.findPassword(USER.id()))
        .thenReturn(
            Optional.of(
                new IdentityRepository.PasswordIdentity(7L, encoder.encode(PASSWORD), 5, NOW)));

    service.resetPassword("token", "brand-new-passphrase-7");

    verify(identities).replacePassword(eq(7L), anyString());
    verify(refreshTokens).revokeAllForUser(USER.id());
  }

  private static Instant expiry(long hours) {
    return NOW.plusSeconds(hours * 3600);
  }

  private static void assertThatCode(Runnable action, String code) {
    assertThatThrownBy(action::run)
        .isInstanceOf(ApiException.class)
        .extracting(e -> ((ApiException) e).code())
        .isEqualTo(code);
  }
}
