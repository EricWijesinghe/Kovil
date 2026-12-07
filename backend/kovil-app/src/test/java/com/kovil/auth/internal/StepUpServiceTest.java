package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.auth.api.OtpChannel;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.user.api.UserAccounts;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class StepUpServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final Actor DEV = new Actor(9L, Set.of(Role.DEVELOPER));

  private static final Actor CUSTOMER = new Actor(7L, Set.of());

  private StaffLoginService staff;
  private StepUpGrantRepository grants;
  private IdentityRepository identities;
  private OtpService otp;
  private UserAccounts accounts;
  private StepUpService service;

  @BeforeEach
  void setUp() {
    staff = mock(StaffLoginService.class);
    grants = mock(StepUpGrantRepository.class);
    identities = mock(IdentityRepository.class);
    otp = mock(OtpService.class);
    accounts = mock(UserAccounts.class);
    when(identities.hasTotp(9L)).thenReturn(true);
    service =
        new StepUpService(
            staff,
            grants,
            identities,
            otp,
            accounts,
            mock(RateLimiter.class),
            Clock.fixed(NOW, Clock.systemUTC().getZone()));
  }

  @Test
  void customerWithoutTotpPassesWithOtpToOwnEmail() {
    when(identities.hasTotp(7L)).thenReturn(false);
    when(accounts.ownEmail(7L)).thenReturn(Optional.of("a@example.com"));

    AuthDtos.StepUpToken issued = service.issue(CUSTOMER, "123456", OtpChannel.EMAIL);

    verify(otp).verify(OtpChannel.EMAIL, "a@example.com", "123456");
    assertThat(issued.expiresAt()).isEqualTo(NOW.plusSeconds(300));
    verify(grants).insert(any(), eq(7L), eq(issued.expiresAt()));
  }

  @Test
  void enrolledTotpCannotBeBypassedWithOtp() {
    assertThatThrownBy(() -> service.issue(DEV, "000000", OtpChannel.EMAIL))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.UNAUTHORIZED));
    verifyNoInteractions(otp);
    verify(grants, never()).insert(any(), anyLong(), any());
  }

  @Test
  void otpPathRequiresChannelWhenNoTotp() {
    when(identities.hasTotp(7L)).thenReturn(false);

    assertThatThrownBy(() -> service.issue(CUSTOMER, "123456", null))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.BAD_REQUEST));
    verifyNoInteractions(otp);
  }

  @Test
  void otpSendIsRefusedWhenTotpEnrolled() {
    assertThatThrownBy(() -> service.sendOtp(DEV, OtpChannel.EMAIL, null))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.BAD_REQUEST));
    verifyNoInteractions(otp);
  }

  @Test
  void otpSendGoesOnlyToTheCallersOwnPhone() {
    when(identities.hasTotp(7L)).thenReturn(false);
    when(accounts.ownPhone(7L)).thenReturn(Optional.of("+821012345678"));
    ClientInfo info = new ClientInfo("1.2.3.4", null, null, "en");

    service.sendOtp(CUSTOMER, OtpChannel.PHONE, info);

    verify(otp).send(OtpChannel.PHONE, "+821012345678", info);
  }

  @Test
  void wrongTotpIssuesNothing() {
    when(staff.verifyTotp(9L, "000000")).thenReturn(false);

    assertThatThrownBy(() -> service.issue(DEV, "000000", null))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.UNAUTHORIZED));
    verify(grants, never()).insert(any(), anyLong(), any());
  }

  @Test
  void validTotpMintsFiveMinuteTokenAndStoresOnlyHash() {
    when(staff.verifyTotp(9L, "123456")).thenReturn(true);

    AuthDtos.StepUpToken issued = service.issue(DEV, "123456", null);

    assertThat(issued.expiresAt()).isEqualTo(NOW.plusSeconds(300));
    verify(grants)
        .insert(eq(StepUpService.sha256(issued.stepUpToken())), eq(9L), eq(issued.expiresAt()));
  }

  @Test
  void missingTokenIsNeverConsumedAndSkipsLookup() {
    assertThat(service.consume(DEV, null)).isFalse();
    assertThat(service.consume(DEV, " ")).isFalse();
    verify(grants, never()).consume(any(), anyLong(), any());
  }

  @Test
  void tokenIsConsumedAgainstCallerAndClock() {
    when(grants.consume(any(), eq(9L), eq(NOW))).thenReturn(true);

    assertThat(service.consume(DEV, "tok")).isTrue();
    verify(grants).consume(eq(StepUpService.sha256("tok")), eq(9L), eq(NOW));
  }

  @Test
  void replayOfAConsumedTokenIsRefused() {
    when(grants.consume(any(), eq(9L), eq(NOW))).thenReturn(true, false);

    assertThat(service.consume(DEV, "tok")).isTrue();
    assertThat(service.consume(DEV, "tok")).isFalse();
  }

  @Test
  void tokenOfAnotherActorIsNotConsumed() {
    when(grants.consume(any(), eq(9L), eq(NOW))).thenReturn(true);

    assertThat(service.consume(new Actor(10L, Set.of(Role.DEVELOPER)), "tok")).isFalse();
  }
}
