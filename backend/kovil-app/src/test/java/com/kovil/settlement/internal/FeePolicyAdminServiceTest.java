package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeChangeRequest;
import com.kovil.settlement.api.FeeRateChanged;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class FeePolicyAdminServiceTest {

  private static final Instant NOW = Instant.parse("2027-01-01T00:00:00Z");
  private static final Actor ADMIN = new Actor(900L, Set.of());

  private FeePolicyAdminRepository repository;
  private AuditWriter audit;
  private ApplicationEventPublisher events;
  private FeePolicyAdminService service;

  @BeforeEach
  void setUp() {
    repository = mock(FeePolicyAdminRepository.class);
    audit = mock(AuditWriter.class);
    events = mock(ApplicationEventPublisher.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    service =
        new FeePolicyAdminService(
            repository, mock(FeePolicyRepository.class), audit, clock, events);
  }

  @Test
  void paymentDecreaseAppliesNowRecordsActorAndNoticesSellers() {
    when(repository.currentPaymentBp(eq("OVERSEAS_CARD"), any())).thenReturn(Optional.of(340));
    when(repository.paymentPending("OVERSEAS_CARD")).thenReturn(false);
    when(repository.nextPaymentVersion("OVERSEAS_CARD")).thenReturn(2);
    when(repository.sellersAffected(null)).thenReturn(List.of(21L, 22L));

    service.changePaymentFee(ADMIN, new PaymentFeeChangeRequest("OVERSEAS_CARD", 320, null));

    verify(repository)
        .insertPayment(
            any(UUID.class), eq(2), eq("OVERSEAS_CARD"), eq(320), eq(NOW), eq(900L), eq(NOW));
    verify(events).publishEvent(new FeeRateChanged("OVERSEAS_CARD", 320, NOW, List.of(21L, 22L)));
  }

  @Test
  void paymentIncreaseRequiresThirtyDayNoticeBeforeInsert() {
    when(repository.currentPaymentBp(eq("DOMESTIC_CARD"), any())).thenReturn(Optional.of(220));
    when(repository.paymentPending("DOMESTIC_CARD")).thenReturn(false);

    assertThatThrownBy(
            () ->
                service.changePaymentFee(
                    ADMIN,
                    new PaymentFeeChangeRequest("DOMESTIC_CARD", 300, NOW.plusSeconds(86_400))))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("30 days");

    verify(repository, org.mockito.Mockito.never())
        .insertPayment(any(), anyInt(), anyString(), anyInt(), any(), anyLong(), any());
    verify(events, org.mockito.Mockito.never()).publishEvent(any());
  }
}
