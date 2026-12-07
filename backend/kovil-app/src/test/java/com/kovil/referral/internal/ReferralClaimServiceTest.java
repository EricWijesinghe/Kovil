package com.kovil.referral.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.referral.api.ReferralDtos.ClaimResult;
import com.kovil.referral.api.ReferralEvents;
import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ReferralClaimServiceTest {

  private static final long REFEREE = 2L;
  private static final long REFERRER = 1L;
  private static final String CODE = "ABCD2345";

  private ReferralRepository repository;
  private ApplicationEventPublisher events;
  private ReferralClaimService service;

  @BeforeEach
  void setUp() {
    repository = mock(ReferralRepository.class);
    events = mock(ApplicationEventPublisher.class);
    BlindIndex blindIndex = mock(BlindIndex.class);
    when(blindIndex.of(anyString(), anyString())).thenAnswer(i -> "h:" + i.getArgument(1));
    service = new ReferralClaimService(repository, blindIndex, events);
    when(repository.accountCreatedAt(REFEREE)).thenReturn(Optional.of(Instant.now()));
    when(repository.welcomeBlocked(any(), any(), any(), anyInt())).thenReturn(false);
    when(repository.insertWelcomePack(eq(REFEREE), anyString())).thenReturn(true);
  }

  @Test
  void oldAccountClaimsNothing() {
    when(repository.accountCreatedAt(REFEREE))
        .thenReturn(Optional.of(Instant.now().minusSeconds(60L * 60 * 24 * 30)));

    ClaimResult result = service.claim(REFEREE, CODE, "1.2.3.4", "dev");

    assertThat(result).isEqualTo(new ClaimResult(false, false));
    verify(repository, never()).insertFingerprint(anyLong(), any(), any());
  }

  @Test
  void validCodeAttributesAndIssuesWelcomePack() {
    when(repository.findReferrerId(CODE)).thenReturn(Optional.of(REFERRER));
    when(repository.insertReferral(eq(REFERRER), eq(REFEREE), eq(CODE), eq("ATTRIBUTED"), any()))
        .thenReturn(1);

    ClaimResult result = service.claim(REFEREE, "https://kovil.kr/signup?ref=" + CODE, "ip", "dev");

    assertThat(result).isEqualTo(new ClaimResult(true, true));
    verify(events)
        .publishEvent(
            new ReferralEvents.WelcomePackRequested(REFEREE, ReferralEvents.WELCOME_BUNDLE));
  }

  @Test
  void sameDeviceOrIpIsBlockedWithoutReward() {
    when(repository.findReferrerId(CODE)).thenReturn(Optional.of(REFERRER));
    when(repository.sharesDeviceOrIpWithReferrer(eq(REFERRER), any(), any())).thenReturn(true);
    when(repository.insertReferral(
            eq(REFERRER), eq(REFEREE), eq(CODE), eq("BLOCKED"), eq("DEVICE_OR_IP_MATCH")))
        .thenReturn(1);

    ClaimResult result = service.claim(REFEREE, CODE, "ip", "dev");

    assertThat(result).isEqualTo(new ClaimResult(true, false));
  }

  @Test
  void selfReferralIsRejected() {
    when(repository.findReferrerId(CODE)).thenReturn(Optional.of(REFEREE));

    assertThatThrownBy(() -> service.claim(REFEREE, CODE, "ip", "dev"))
        .isInstanceOf(ApiException.class);
    verify(repository, never()).insertReferral(anyLong(), anyLong(), any(), any(), any());
  }

  @Test
  void unknownCodeIsNotFound() {
    when(repository.findReferrerId(CODE)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.claim(REFEREE, CODE, "ip", "dev"))
        .isInstanceOf(ApiException.class);
  }
}
