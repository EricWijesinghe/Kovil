package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class StepUpServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final Actor DEV = new Actor(9L, Set.of(Role.DEVELOPER));

  private StaffLoginService staff;
  private StepUpGrantRepository grants;
  private StepUpService service;

  @BeforeEach
  void setUp() {
    staff = mock(StaffLoginService.class);
    grants = mock(StepUpGrantRepository.class);
    service =
        new StepUpService(
            staff, grants, mock(RateLimiter.class), Clock.fixed(NOW, Clock.systemUTC().getZone()));
  }

  @Test
  void wrongTotpIssuesNothing() {
    when(staff.verifyTotp(9L, "000000")).thenReturn(false);

    assertThatThrownBy(() -> service.issue(DEV, "000000"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.UNAUTHORIZED));
    verify(grants, never()).insert(any(), anyLong(), any());
  }

  @Test
  void validTotpMintsFiveMinuteTokenAndStoresOnlyHash() {
    when(staff.verifyTotp(9L, "123456")).thenReturn(true);

    AuthDtos.StepUpToken issued = service.issue(DEV, "123456");

    assertThat(issued.expiresAt()).isEqualTo(NOW.plusSeconds(300));
    verify(grants)
        .insert(eq(StepUpService.sha256(issued.stepUpToken())), eq(9L), eq(issued.expiresAt()));
  }

  @Test
  void missingTokenIsNeverSatisfiedAndSkipsLookup() {
    assertThat(service.isSatisfied(DEV, null)).isFalse();
    assertThat(service.isSatisfied(DEV, " ")).isFalse();
    verify(grants, never()).isValid(any(), anyLong(), any());
  }

  @Test
  void tokenIsCheckedAgainstCallerAndClock() {
    when(grants.isValid(any(), eq(9L), eq(NOW))).thenReturn(true);

    assertThat(service.isSatisfied(DEV, "tok")).isTrue();
    assertThat(service.isSatisfied(new Actor(10L, Set.of(Role.DEVELOPER)), "tok")).isFalse();
  }
}
