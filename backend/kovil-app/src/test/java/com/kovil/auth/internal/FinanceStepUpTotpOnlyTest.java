package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.auth.api.OtpChannel;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserAccounts;
import java.time.Clock;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** ADR-056 / M-48: FINANCE step-up is TOTP only. OTP fallback is refused for finance. */
class FinanceStepUpTotpOnlyTest {

  private static final Actor FINANCE = new Actor(7L, Set.of(Role.FINANCE));

  private final IdentityRepository identities = mock(IdentityRepository.class);
  private final OtpService otp = mock(OtpService.class);
  private final StepUpService service =
      new StepUpService(
          mock(StaffLoginService.class),
          mock(StepUpGrantRepository.class),
          identities,
          otp,
          mock(UserAccounts.class),
          mock(RateLimiter.class),
          Clock.systemUTC());

  @Test
  void financeWithoutTotpCannotGetOtpStepUp() {
    when(identities.hasTotp(7L)).thenReturn(false);
    assertThatThrownBy(() -> service.issue(FINANCE, "123456", OtpChannel.EMAIL))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("requires TOTP");
  }

  @Test
  void financeCannotRequestOtpEvenWithTotpEnrolled() {
    when(identities.hasTotp(7L)).thenReturn(true);
    assertThatThrownBy(() -> service.sendOtp(FINANCE, OtpChannel.PHONE, null))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("requires TOTP");
  }
}
