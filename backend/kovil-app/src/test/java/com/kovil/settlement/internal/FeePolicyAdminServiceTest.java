package com.kovil.settlement.internal;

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

import com.kovil.audit.AuditWriter;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeChangeRequest;
import com.kovil.settlement.api.PaymentFeeChanged;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class FeePolicyAdminServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static final Actor ADMIN = new Actor(1L, Set.of(Role.ADMIN));

  private final FeePolicyAdminRepository repository = mock(FeePolicyAdminRepository.class);
  private final FeePolicyRepository policies = mock(FeePolicyRepository.class);
  private final StepUpVerifier stepUp = mock(StepUpVerifier.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final FeePolicyAdminService service =
      new FeePolicyAdminService(
          repository,
          policies,
          mock(AuditWriter.class),
          Clock.fixed(NOW, ZoneOffset.UTC),
          stepUp,
          events);

  @Test
  void paymentFeeChangeWithoutStepUpIsRejectedBeforeAnyWrite() {
    // Arrange
    when(repository.currentPaymentBp(anyString(), any())).thenReturn(Optional.of(340));
    when(stepUp.consume(any(), any())).thenReturn(false);
    var request = new PaymentFeeChangeRequest("OVERSEAS_CARD", 220, NOW.plus(Duration.ofDays(31)));

    // Act / Assert
    assertThatThrownBy(() -> service.changePaymentFee(ADMIN, request, null))
        .isInstanceOf(ProblemException.class);
    verify(repository, never())
        .insertPayment(any(), anyInt(), anyString(), anyInt(), any(), anyLong(), any());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void paymentFeeChangeWithValidStepUpWritesNewVersion() {
    // Arrange
    when(repository.currentPaymentBp(anyString(), any())).thenReturn(Optional.of(340));
    when(repository.nextPaymentVersion(anyString())).thenReturn(2);
    when(stepUp.consume(any(), any())).thenReturn(true);
    var request = new PaymentFeeChangeRequest("OVERSEAS_CARD", 220, NOW.plus(Duration.ofDays(31)));

    // Act
    service.changePaymentFee(ADMIN, request, "token");

    // Assert
    Instant effective = NOW; // a decrease applies immediately
    verify(repository)
        .insertPayment(
            any(UUID.class), eq(2), eq("OVERSEAS_CARD"), eq(220), eq(effective), eq(1L), eq(NOW));
    verify(events).publishEvent(new PaymentFeeChanged("OVERSEAS_CARD", 220, effective));
  }
}
