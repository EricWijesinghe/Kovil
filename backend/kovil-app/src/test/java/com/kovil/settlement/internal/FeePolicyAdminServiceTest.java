package com.kovil.settlement.internal;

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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeChangeRequest;
import com.kovil.settlement.api.FeePolicyDtos.PgContractRateChangeRequest;
import com.kovil.settlement.api.PaymentFeeChanged;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.SettingsService;
import com.kovil.system.registry.SettingJson;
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
  private final SettingsService settings = mock(SettingsService.class);
  private final FeePolicyAdminService service =
      new FeePolicyAdminService(
          repository,
          policies,
          mock(AuditWriter.class),
          Clock.fixed(NOW, ZoneOffset.UTC),
          stepUp,
          events,
          settings);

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

  @Test
  void pgRateWithoutStepUpIsRejectedBeforeAnyWrite() {
    // Arrange
    when(stepUp.consume(any(), any())).thenReturn(false);

    // Act / Assert
    assertThatThrownBy(
            () -> service.changePgContractRate(ADMIN, new PgContractRateChangeRequest(30), null))
        .isInstanceOf(ProblemException.class);
    verifyNoInteractions(settings);
  }

  @Test
  void pgRateWriteStoresDigitsThroughSettingsRegistry() {
    // Arrange
    when(stepUp.consume(any(), any())).thenReturn(true);

    // Act
    var view = service.changePgContractRate(ADMIN, new PgContractRateChangeRequest(30), "token");

    // Assert
    assertThat(view.rateBp()).isEqualTo(30);
    verify(settings).update(ADMIN, "fees.pg.tossContractRateBp", SettingJson.of("30"), null);
  }

  @Test
  void pgRateNullClearsToNotSet() {
    // Arrange
    when(stepUp.consume(any(), any())).thenReturn(true);

    // Act
    var view = service.changePgContractRate(ADMIN, new PgContractRateChangeRequest(null), "token");

    // Assert
    assertThat(view.rateBp()).isNull();
    verify(settings).update(ADMIN, "fees.pg.tossContractRateBp", SettingJson.of(""), null);
  }

  @Test
  void pgRateReadMapsStoredTextToNullableRate() {
    // Arrange
    when(settings.resolveText("fees.pg.tossContractRateBp")).thenReturn("");
    assertThat(service.pgContractRate().rateBp()).isNull();

    // Act / Assert
    when(settings.resolveText("fees.pg.tossContractRateBp")).thenReturn("30");
    assertThat(service.pgContractRate().rateBp()).isEqualTo(30);
  }
}
